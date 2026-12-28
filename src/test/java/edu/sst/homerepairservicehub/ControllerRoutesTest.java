package edu.sst.homerepairservicehub;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:foundation",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class ControllerRoutesTest {
    @Autowired CustomerProfileRepository profiles;
    @Autowired RepairRequestRepository requests;

    private MockMvc mvc;
    private CustomerProfile sam;
    private RepairRequest tap;

    @BeforeEach
    void setUp(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        tap = requests.findAll().get(0);
        sam = tap.getOwner();
    }

    @Test
    void findsSingleRecordsByIdWithoutExposingEntities() throws Exception {
        mvc.perform(get("/api/profiles/{id}", sam.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("sam@example.test"));
        mvc.perform(get("/api/listings/{id}", tap.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Leaking kitchen tap"))
                .andExpect(jsonPath("$.customerId").value(sam.getId().intValue()))
                .andExpect(jsonPath("$.owner").doesNotExist());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/profiles", "/api/listings", "/api/listings/by-owner"})
    void distinguishesInvalidIdsFromMissingRecords(String path) throws Exception {
        for (String id : List.of("0", "-1", "abc", "1.5")) {
            mvc.perform(get(path + "/" + id)).andExpect(status().isBadRequest());
        }
        mvc.perform(get(path + "/999999")).andExpect(status().isNotFound());
    }

    @Test
    void searchTrimsAndMatchesOnlyWholeTagsIgnoringCase() throws Exception {
        mvc.perform(get("/api/profiles/search").param("tag", "  North-DISTRICT "))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].name").value("Sam Patel"));
        mvc.perform(get("/api/listings/search").param("tag", "  PLUMBING  "))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].title").value(tap.getTitle()));
        mvc.perform(get("/api/listings/search").param("tag", "plumb"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/profiles/search", "/api/listings/search"})
    void requiresOneToFortyCharactersAfterTrimming(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isBadRequest());
        for (String tag : List.of("", "   ", "x".repeat(41))) {
            mvc.perform(get(path).param("tag", tag)).andExpect(status().isBadRequest());
        }
        mvc.perform(get(path).param("tag", " " + "x".repeat(40) + " "))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    void existingOwnerWithoutListingsReturnsAnEmptyPage() throws Exception {
        var other = profiles.save(new CustomerProfile("Alex Rao", "alex@example.test",
                "West District", Set.of("west")));
        mvc.perform(get("/api/listings/by-owner/{id}", other.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").isEmpty());
        requests.save(new RepairRequest(other, "New wiring", "Replace wiring", Set.of("wiring")));
        mvc.perform(get("/api/listings/by-owner/{id}", sam.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(tap.getId().intValue()));
    }

    @Test
    void filtersBeforeApplyingPageAndSize() throws Exception {
        requests.save(new RepairRequest(sam, "New wiring", "Replace wiring", Set.of("wiring")));
        requests.save(new RepairRequest(sam, "Blocked sink", "Clear blocked sink", Set.of("plumbing", "PLUMBING")));
        mvc.perform(get("/api/listings/search?tag=plumbing&page=1&size=1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Blocked sink"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));
        mvc.perform(get("/api/listings/search?tag=plumbing&page=2&size=1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").isEmpty());
        mvc.perform(get("/api/listings/by-owner/{id}?page=1&size=1", sam.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].title").value("New wiring"));
    }

    private List<String> collectionRoutes() {
        return List.of("/api/profiles", "/api/listings", "/api/profiles/search?tag=north-district",
                "/api/listings/search?tag=plumbing", "/api/listings/by-owner/" + sam.getId());
    }

    @Test
    void allCollectionsUseDefaultPageAndSize() throws Exception {
        for (String route : collectionRoutes()) {
            mvc.perform(get(route))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content.length()").value(1))
                    .andExpect(jsonPath("$.content[0].id").isNumber())
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.size").value(10))
                    .andExpect(jsonPath("$.totalElements").value(1))
                    .andExpect(jsonPath("$.totalPages").value(1))
                    .andExpect(jsonPath("$.first").value(true))
                    .andExpect(jsonPath("$.last").value(true));
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {7, Integer.MAX_VALUE})
    void outOfRangePagesKeepTheRequestedIndexAndMatchingTotals(int index) throws Exception {
        for (String route : collectionRoutes()) {
            mvc.perform(get(route).param("page", String.valueOf(index)).param("size", "3"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isEmpty())
                    .andExpect(jsonPath("$.page").value(index))
                    .andExpect(jsonPath("$.size").value(3))
                    .andExpect(jsonPath("$.totalElements").value(1))
                    .andExpect(jsonPath("$.totalPages").value(1))
                    .andExpect(jsonPath("$.first").value(false))
                    .andExpect(jsonPath("$.last").value(true));
        }
    }

    @Test
    void noMatchesAreBothFirstAndLastEvenForANonzeroPage() throws Exception {
        var other = profiles.save(new CustomerProfile("Alex Rao", "alex@example.test",
                "West District", Set.of("west")));
        for (String route : List.of("/api/profiles/search?tag=missing", "/api/listings/search?tag=missing",
                "/api/listings/by-owner/" + other.getId())) {
            mvc.perform(get(route).param("page", "3"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isEmpty())
                    .andExpect(jsonPath("$.page").value(3))
                    .andExpect(jsonPath("$.totalElements").value(0))
                    .andExpect(jsonPath("$.totalPages").value(0))
                    .andExpect(jsonPath("$.first").value(true))
                    .andExpect(jsonPath("$.last").value(true));
        }
    }

    @Test
    void profileSearchCountsDistinctMatchesAndRoundsUpPartialPages() throws Exception {
        for (int i = 0; i < 3; i++) {
            profiles.save(new CustomerProfile("Alex " + i, "alex" + i + "@example.test",
                    "West District", Set.of("west", "WEST")));
        }
        mvc.perform(get("/api/profiles/search?tag=west&size=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));
        mvc.perform(get("/api/profiles/search?tag=west&size=2&page=1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Alex 2"))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void allCollectionsValidatePaging() throws Exception {
        for (String path : List.of("/api/profiles", "/api/listings", "/api/profiles/search",
                "/api/listings/search", "/api/listings/by-owner/" + sam.getId())) {
            for (String query : List.of("page=-1", "size=0", "size=101", "size=abc", "page=1.5")) {
                mvc.perform(get(path + "?tag=plumbing&" + query)).andExpect(status().isBadRequest());
            }
            mvc.perform(get(path + "?tag=plumbing&page=0&size=100")).andExpect(status().isOk());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/profiles", "/api/listings"})
    void writeRoutesRejectMissingAndMalformedBodies(String path) throws Exception {
        for (String body : List.of("", "{", "null", "{} {}")) {
            for (var request : List.of(post(path), put(path + "/1"), patch(path + "/1"))) {
                mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body))
                        .andExpect(status().isBadRequest());
            }
        }
    }
}
