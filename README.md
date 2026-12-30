# Home Repair Service Hub

Spring Boot Lab 03. Customers create repair requests, search by area or repair category, and list the jobs belonging to one customer. Each repair request has one existing owner.

## Run locally

Use JDK 17 or newer and set `JAVA_HOME` to the JDK directory. The Maven wrapper downloads Maven and dependencies on the first run. Run these commands from the repository root.

**Windows PowerShell**

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

**macOS or Linux**

```sh
./mvnw test
./mvnw spring-boot:run
```

Open [the profile list](http://localhost:8080/api/profiles) or [the plumbing search](http://localhost:8080/api/listings/search?tag=plumbing). The default base URL is `http://localhost:8080`.

### Database and sample records

The application uses Spring Data JPA with embedded H2. Hibernate updates the schema at startup. The default URL is `jdbc:h2:file:./data/home-repair`. Start the app from the same directory to reuse the database after a restart. Git ignores the local `data/` directory.

When there are no profiles, the app creates Sam Patel (`sam@example.test`, area tag `north-district`) and a repair request titled **Leaking kitchen tap** tagged `plumbing`. To use a disposable database, set `SPRING_DATASOURCE_URL` to `jdbc:h2:mem:demo` before starting the app. In-memory data lasts until the process stops. The automated tests use their own in-memory database.

## API

Send JSON with `Content-Type: application/json`. POST returns 201. Successful reads, PUT and PATCH return 200.

| Method | Customer profiles | Repair requests |
| --- | --- | --- |
| POST | `/api/profiles` | `/api/listings` |
| GET | `/api/profiles` | `/api/listings` |
| GET | `/api/profiles/{id}` | `/api/listings/{id}` |
| PUT | `/api/profiles/{id}` | `/api/listings/{id}` |
| PATCH | `/api/profiles/{id}` | `/api/listings/{id}` |
| GET | `/api/profiles/search?tag=north-district` | `/api/listings/search?tag=plumbing` |
| GET | | `/api/listings/by-owner/{ownerId}` |

### Create a profile and a repair request

Send this body to `POST /api/profiles`. Use a unique email for each new profile.

```json
{
  "name": "Alex Rao",
  "email": "alex@example.test",
  "description": "Customer in West District",
  "tags": ["west"]
}
```

Copy the returned `id` into `customerId` in the body for `POST /api/listings`. The example assumes the new profile has ID 2.

```json
{
  "customerId": 2,
  "title": "Loose kitchen tap",
  "description": "Water leaks at the base",
  "tags": ["plumbing"]
}
```

### Updates and validation

Separate create, replace and patch DTOs keep generated IDs out of write requests. Responses contain the resource ID and its editable fields. A listing returns the owner's ID in `customerId`. The API does not return the full customer entity.

- POST and PUT require all editable fields. PUT replaces them and preserves the generated ID.
- PATCH changes only supplied fields. For example, `{"description":"Leak near the handle"}` preserves the title, owner and tags. An empty object is a no-op. Explicit null returns 400. Use `{"tags":[]}` to clear tags.
- Names and titles accept 2–100 characters, descriptions 5–1000. Whitespace is trimmed. Contact emails must be valid, unique ignoring case and at most 254 characters.
- Provide an array of up to 10 nonblank tags, each 1–40 characters after trimming. Search matches a whole tag ignoring case. IDs must be positive.

### Pagination

All five collection routes accept `page` (zero-based, default 0) and `size` (1–100, default 10). The database applies filters before pagination and orders by ascending ID. For example, on a newly seeded database `GET /api/listings/search?tag=Plumbing&page=0&size=1` returns the following page.

```json
{
  "content": [
    {
      "id": 1,
      "customerId": 1,
      "title": "Leaking kitchen tap",
      "description": "Kitchen tap leaks at the base",
      "tags": ["plumbing"]
    }
  ],
  "page": 0,
  "size": 1,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

Out-of-range pages return 200 with empty content and the original matching totals. With no matches, both totals are zero and both flags are true. An existing owner with no listings returns an empty page. An unknown owner returns 404.

### Errors

Invalid fields, malformed JSON and invalid parameters return 400. Missing records return 404 and duplicate emails return 409. The handler preserves framework statuses such as 405 and 415. A missing search tag produces this response.

```json
{
  "status": 400,
  "message": "Missing request parameter",
  "path": "/api/listings/search",
  "errors": {"tag": "Required parameter is missing"}
}
```

Unexpected failures are logged server-side. The client receives 500 with the message `Internal server error` and an empty `errors` object.

## Verification

Import the [Postman collection](postman/HomeRepairServiceHub.postman_collection.json) and run all three folders in order. Keep `baseUrl` at its default or set it to your local server URL without a trailing slash. The collection saves generated IDs and uses unique email addresses on every run. Each run adds two profiles and two listings, so use a test database.

With the app running and Node.js installed, you can also run the same checks from a second terminal.

```sh
npx --yes newman@6 run postman/HomeRepairServiceHub.postman_collection.json
```

| Check | Verified result |
| --- | --- |
| Maven test suite | 43 tests passed, including validation, persistence, pagination, duplicate emails and exception handling |
| Postman collection via Newman | 38 requests and 76 assertions passed per run, twice against the same database |
| Restart | Both collections matched their saved values after restarting with file-based H2 |
| Unexpected error | `GlobalExceptionHandlerTest.unexpectedFailureHidesInternalDetails` simulated a service failure and verified the safe 500 response |

The test suite deliberately triggers constraint violations and a simulated exception. The corresponding log entries are expected. Use the Maven test summary to check the outcome.
