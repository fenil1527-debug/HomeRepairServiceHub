package edu.sst.homerepairservicehub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import jakarta.persistence.EntityManager;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:foundation",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class ProjectFoundationTest {
    @Autowired CustomerProfileRepository profiles;
    @Autowired RepairRequestRepository requests;
    @Autowired EntityManager entityManager;
    @Autowired WebApplicationContext context;

    @Test
    void existingRoutesExposePersistedProfilesAndTheirListings() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();
        var owner = profiles.save(new CustomerProfile("Alex Rao", "alex@example.test",
                "West District", Set.of("west")));
        requests.saveAndFlush(new RepairRequest(owner, "Loose hinge", "Door needs repair",
                Set.of("carpentry")));
        entityManager.clear();

        mvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.email == 'alex@example.test')].id")
                        .value(org.hamcrest.Matchers.contains(owner.getId().intValue())));
        mvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.title == 'Loose hinge')].customerId")
                        .value(org.hamcrest.Matchers.contains(owner.getId().intValue())));
    }

    @Test
    void demoTagsAndMultipleListingsSurviveReload() {
        CustomerProfile sam = profiles.findAll().stream()
                .filter(profile -> profile.getTags().contains("north-district"))
                .findFirst().orElseThrow();
        assertThat(sam.getEmail()).isEqualTo("sam@example.test");
        requests.saveAndFlush(new RepairRequest(sam, "Broken light", "Bulb flickers", Set.of("electrical")));
        entityManager.clear();

        var listings = requests.findAll();
        assertThat(listings).hasSize(2).allSatisfy(listing -> {
            assertThat(listing.getId()).isNotNull();
            assertThat(listing.getOwner().getId()).isEqualTo(sam.getId());
        });
        assertThat(listings).filteredOn(listing -> listing.getTags().contains("plumbing"))
                .extracting(RepairRequest::getTitle).containsExactly("Leaking kitchen tap");
    }

    @Test
    void contactEmailMustBeUniqueIgnoringCase() {
        var duplicate = new CustomerProfile("Another customer", "SAM@example.test",
                "South District", Set.of("south"));
        assertThatThrownBy(() -> profiles.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void cannotPersistListingForUnknownOwner() {
        var missing = profiles.getReferenceById(999L);
        var request = new RepairRequest(missing, "Broken light", "Bulb flickers", Set.of("electrical"));
        assertThatThrownBy(() -> requests.saveAndFlush(request))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
