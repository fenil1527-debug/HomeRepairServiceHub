package edu.sst.homerepairservicehub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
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
class RequestValidationTest {
    private static final String PROFILE = """
            {"name":"  Alex Rao  ","email":"alex@example.test","description":"West District","tags":[" west "]}
            """;
    private static final String LISTING = """
            {"customerId":%d,"title":"  Loose door  ","description":"Broken hinge","tags":[" carpentry "]}
            """;

    @Autowired CustomerProfileRepository profiles;
    @Autowired RepairRequestRepository requests;
    @Autowired EntityManager entityManager;

    private MockMvc mvc;
    private long profileId;
    private long listingId;

    @BeforeEach
    void setUp(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        profileId = profiles.findAll().get(0).getId();
        listingId = requests.findAll().get(0).getId();
    }

    @Test
    void acceptsValidCreatesAndReplacementsAndTrimsValues() throws Exception {
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content(PROFILE))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.name").value("Alex Rao"))
                .andExpect(jsonPath("$.tags[0]").value("west"));
        mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON).content(LISTING.formatted(profileId)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.title").value("Loose door"))
                .andExpect(jsonPath("$.tags[0]").value("carpentry"));
        mvc.perform(put("/api/profiles/{id}", profileId).contentType(MediaType.APPLICATION_JSON)
                        .content(PROFILE.replace("alex@", "other@")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value((int) profileId));
        mvc.perform(put("/api/listings/{id}", listingId).contentType(MediaType.APPLICATION_JSON)
                        .content(LISTING.formatted(profileId)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value((int) listingId));
        entityManager.flush();
        entityManager.clear();
        assertThat(profiles.findById(profileId).orElseThrow().getName()).isEqualTo("Alex Rao");
        assertThat(requests.findById(listingId).orElseThrow().getTitle()).isEqualTo("Loose door");
    }

    @Test
    void rejectsBadCreatesAndIncompleteReplacementsWithoutChangingData() throws Exception {
        for (String body : List.of("{}", "{", PROFILE.replace("alex@example.test", "bad-email"),
                PROFILE.replace("Alex Rao", "A"), PROFILE.replace("West District", " abc "),
                PROFILE.replace("[\" west \"]", "null"))) {
            mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
            mvc.perform(put("/api/profiles/{id}", profileId).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        String listing = LISTING.formatted(profileId);
        for (String body : List.of("{}", LISTING.formatted(0), LISTING.formatted(-1),
                LISTING.replace("%d", "1.7"), LISTING.replace("%d", "\"1\""),
                listing.replace("Loose door", " "), listing.replace("Broken hinge", "abcd"),
                listing.replace("[\" carpentry \"]", "[null]"))) {
            mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
            mvc.perform(put("/api/listings/{id}", listingId).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        assertDemoUnchanged();
    }

    @Test
    void rejectsInvalidPatchesBeforeApplyingAnyFields() throws Exception {
        for (String path : List.of("/api/profiles/" + profileId, "/api/listings/" + listingId)) {
            for (String body : List.of("{\"description\":null}", "{\"tags\":null}", "{\"tags\":[\" \"]}",
                    "{\"tags\":[null]}", "{\"tags\":[42]}", "{\"tags\":[\"" + "x".repeat(41) + "\"]}",
                    "{\"tags\":[" + "\"a\",".repeat(10) + "\"a\"]}",
                    "{\"description\":\"" + "x".repeat(1001) + "\"}")) {
                mvc.perform(patch(path).contentType(MediaType.APPLICATION_JSON).content(body))
                        .andExpect(status().isBadRequest());
            }
        }
        for (String body : List.of("{\"name\":null}", "{\"email\":null}", "{\"email\":\" \"}",
                "{\"name\":\"Changed\",\"email\":\"invalid\"}", "{\"name\":\"  a  \"}")) {
            mvc.perform(patch("/api/profiles/{id}", profileId).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        for (String body : List.of("{\"title\":null}", "{\"customerId\":null}", "{\"customerId\":\"\"}",
                "{\"title\":\"Changed\",\"customerId\":0}", "{\"title\":\"" + "t".repeat(101) + "\"}")) {
            mvc.perform(patch("/api/listings/{id}", listingId).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        assertDemoUnchanged();
    }

    @Test
    void acceptsTrimmedUpperBoundsAndRejectsOverlongEmail() throws Exception {
        String tags = "[\"" + "t".repeat(40) + "\",\"2\",\"3\",\"4\",\"5\",\"6\",\"7\",\"8\",\"9\",\"10\"]";
        String email = "a".repeat(64) + "@" + ("b".repeat(62) + ".").repeat(2) + "c".repeat(58) + ".test";
        String body = """
                {"name":" %s ","email":"%s","description":" %s ","tags":%s}
                """.formatted("x".repeat(100), email, "y".repeat(1000), tags);
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.tags.length()").value(10));
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace(".test", ".tests")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void patchPreservesOmittedFieldsAndAllowsClearingTags() throws Exception {
        for (String path : List.of("/api/profiles/" + profileId, "/api/listings/" + listingId)) {
            mvc.perform(patch(path).contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.tags[0]").exists());
            mvc.perform(patch(path).contentType(MediaType.APPLICATION_JSON).content("{\"tags\":[]}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.tags").isEmpty());
        }
        mvc.perform(patch("/api/profiles/{id}", profileId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  Jo  \"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Jo"))
                .andExpect(jsonPath("$.email").value("sam@example.test"));
        mvc.perform(patch("/api/listings/{id}", listingId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"  Fixed  \"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.description").value("Fixed"))
                .andExpect(jsonPath("$.customerId").value((int) profileId));
        entityManager.flush();
        entityManager.clear();
        assertThat(profiles.findById(profileId).orElseThrow().getTags()).isEmpty();
        assertThat(requests.findById(listingId).orElseThrow().getTags()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/profiles", "/api/listings"})
    void rejectsInvalidPathAndQueryValues(String path) throws Exception {
        for (String query : List.of("?page=-1", "?size=0", "?size=101", "?page=abc")) {
            mvc.perform(get(path + query)).andExpect(status().isBadRequest());
        }
        for (String id : List.of("/0", "/-1", "/abc")) {
            mvc.perform(patch(path + id).contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isBadRequest());
        }
    }

    private void assertDemoUnchanged() {
        entityManager.flush();
        entityManager.clear();
        assertThat(profiles.count()).isOne();
        assertThat(requests.count()).isOne();
        var profile = profiles.findById(profileId).orElseThrow();
        var listing = requests.findById(listingId).orElseThrow();
        assertThat(profile.getName()).isEqualTo("Sam Patel");
        assertThat(profile.getEmail()).isEqualTo("sam@example.test");
        assertThat(profile.getTags()).containsExactly("north-district");
        assertThat(listing.getTitle()).isEqualTo("Leaking kitchen tap");
        assertThat(listing.getOwner().getId()).isEqualTo(profileId);
        assertThat(listing.getTags()).containsExactly("plumbing");
    }
}
