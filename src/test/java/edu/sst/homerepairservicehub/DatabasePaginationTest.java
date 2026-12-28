package edu.sst.homerepairservicehub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import edu.sst.homerepairservicehub.service.CustomerProfileService;
import edu.sst.homerepairservicehub.service.RepairRequestService;
import jakarta.persistence.EntityManager;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:foundation",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class DatabasePaginationTest {
    @Autowired CustomerProfileRepository profiles;
    @Autowired RepairRequestRepository listings;
    @Autowired CustomerProfileService profileService;
    @Autowired RepairRequestService listingService;
    @Autowired EntityManager entityManager;

    @Test
    void emailLookupIgnoresCaseAndAllowsKeepingTheSameEmail() {
        var sam = profiles.findByEmailIgnoreCase("SAM@Example.Test").orElseThrow();
        assertThat(profiles.findByEmailIgnoreCase("absent@example.test")).isEmpty();

        var patch = new CustomerProfilePatchRequest();
        patch.setEmail("Sam@example.test");
        assertThat(profileService.patch(sam.getId(), patch).email()).isEqualTo("sam@example.test");
    }

    @Test
    void conflictingEmailIsRejectedBeforeChangingOtherFields() {
        var other = profiles.save(new CustomerProfile("Alex Rao", "alex@example.test",
                "West District", Set.of("west")));
        var patch = new CustomerProfilePatchRequest();
        patch.setName("Changed Name");
        patch.setEmail("SAM@EXAMPLE.TEST");

        assertThatThrownBy(() -> profileService.patch(other.getId(), patch))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        assertThat(other.getEmail()).isEqualTo("alex@example.test");
        assertThat(other.getName()).isEqualTo("Alex Rao");
    }

    @Test
    void servicesAlwaysPageByAscendingIdEvenWhenGivenAnotherSort() {
        var sam = profiles.findByEmailIgnoreCase("sam@example.test").orElseThrow();
        var second = profiles.save(new CustomerProfile("Alex Rao", "alex@example.test",
                "North District", Set.of("north-district", "NORTH-DISTRICT")));
        var sink = listings.save(new RepairRequest(sam, "Blocked sink", "Clear the drain",
                Set.of("plumbing", "PLUMBING")));
        profiles.save(new CustomerProfile("Casey Lee", "casey@example.test",
                "South District", Set.of("south")));
        listings.save(new RepairRequest(second, "New light", "Install new light", Set.of("wiring")));
        entityManager.flush();
        entityManager.clear();

        var page = PageRequest.of(0, 1, Sort.by("id").descending());
        assertThat(profileService.findAll(page).content().get(0).id()).isEqualTo(sam.getId());
        assertThat(listingService.findAll(page).content().get(0).id()).isLessThan(sink.getId());

        var profilesByTag = profileService.searchByTag("North-District", page);
        assertThat(profilesByTag.totalElements()).isEqualTo(2);
        assertThat(profilesByTag.content().get(0).id()).isEqualTo(sam.getId());

        var listingsByTag = listingService.searchByTag("Plumbing", page.next());
        assertThat(listingsByTag.totalElements()).isEqualTo(2);
        assertThat(listingsByTag.content().get(0).id()).isEqualTo(sink.getId());

        var byOwner = listingService.findByOwnerId(sam.getId(), page.next());
        assertThat(byOwner.totalElements()).isEqualTo(2);
        assertThat(byOwner.content().get(0).id()).isEqualTo(sink.getId());
    }
}
