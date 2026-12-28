package edu.sst.homerepairservicehub.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.delegatesTo;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.exception.CustomerProfileNotFoundException;
import edu.sst.homerepairservicehub.exception.DuplicateCustomerProfileEmailException;
import edu.sst.homerepairservicehub.exception.InvalidRequestException;
import edu.sst.homerepairservicehub.exception.RepairRequestNotFoundException;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:foundation",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ServiceExceptionTest {
    @Autowired CustomerProfileService profiles;
    @Autowired RepairRequestService listings;
    @Autowired CustomerProfileRepository profileRepository;
    @Autowired RepairRequestRepository listingRepository;
    @Autowired RequestChecks checks;

    @Test
    void missingRecordsAndOwnersReportTheCorrectResource() {
        assertThatThrownBy(() -> profiles.findById(99999))
                .isInstanceOf(CustomerProfileNotFoundException.class).hasMessageContaining("99999");
        assertThatThrownBy(() -> listings.findById(99999))
                .isInstanceOf(RepairRequestNotFoundException.class).hasMessageContaining("99999");
        assertThatThrownBy(() -> listings.findByOwnerId(99999, PageRequest.of(0, 10)))
                .isInstanceOf(CustomerProfileNotFoundException.class);
        var input = new RepairRequestCreateRequest("Broken tap", 99999L, "Kitchen tap leaks", List.of());
        long before = listingRepository.count();
        assertThatThrownBy(() -> listings.create(input)).isInstanceOf(CustomerProfileNotFoundException.class);
        assertThat(listingRepository.count()).isEqualTo(before);
    }

    @Test
    void invalidValuesReachingServicesAreRejected() {
        assertThatThrownBy(() -> profiles.findById(0)).isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> listings.searchByTag("  ", PageRequest.of(0, 10)))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> profiles.findAll(PageRequest.of(0, 101)))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> listings.create(null)).isInstanceOf(InvalidRequestException.class);
        var input = new CustomerProfileCreateRequest("Alex", "not-an-email", "West District", List.of());
        assertThatThrownBy(() -> profiles.create(input))
                .isInstanceOf(InvalidRequestException.class).hasMessageContaining("email");
    }

    @Test
    void failedChangesLeaveStoredListingIntact() {
        long id = listingRepository.findAll().get(0).getId();
        var before = listings.findById(id);
        var patch = new RepairRequestPatchRequest();
        patch.setTitle("Changed title");
        patch.setCustomerId(99999L);
        assertThatThrownBy(() -> listings.patch(id, patch)).isInstanceOf(CustomerProfileNotFoundException.class);
        assertThat(listings.findById(id)).isEqualTo(before);

        patch.setCustomerId(0L);
        assertThatThrownBy(() -> listings.patch(id, patch)).isInstanceOf(InvalidRequestException.class);
        assertThat(listings.findById(id)).isEqualTo(before);
    }

    @Test
    @Transactional
    void databaseDuplicateAfterStaleLookupIsTranslated() {
        // Only the lookup is stale. The insert goes to H2 and hits the real unique constraint.
        var stale = mock(CustomerProfileRepository.class, delegatesTo(profileRepository));
        doReturn(Optional.empty()).when(stale).findByEmailIgnoreCase("SAM@example.test");
        var service = new CustomerProfileService(stale, checks);
        var input = new CustomerProfileCreateRequest("Alex", "SAM@example.test", "West District", List.of());
        assertThatThrownBy(() -> service.create(input))
                .isInstanceOf(DuplicateCustomerProfileEmailException.class)
                .hasCauseInstanceOf(DataIntegrityViolationException.class);
    }
}
