package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePageResponse;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.exception.CustomerProfileNotFoundException;
import edu.sst.homerepairservicehub.exception.DuplicateCustomerProfileEmailException;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CustomerProfileService {
    private final RequestChecks checks;
    private final CustomerProfileRepository repository;

    public CustomerProfileService(CustomerProfileRepository repository,
            RequestChecks checks) {
        this.checks = checks;
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public CustomerProfilePageResponse findAll(Pageable pageable) {
        return CustomerProfilePageResponse.from(
                PageQuery.fetch(pageable, repository::findAll).map(this::response));
    }

    @Transactional(readOnly = true)
    public CustomerProfileResponse findById(long id) {
        return response(requireCustomerProfile(id));
    }

    @Transactional(readOnly = true)
    public CustomerProfilePageResponse searchByTag(String tag, Pageable pageable) {
        String normalizedTag = checks.tag(tag);
        return CustomerProfilePageResponse.from(
                PageQuery.fetch(pageable, p -> repository.findDistinctByTag(normalizedTag, p)).map(this::response));
    }

    public CustomerProfileResponse create(CustomerProfileCreateRequest input) {
        checks.body(input);
        checkEmailAvailable(input.email(), null);
        var profile = new CustomerProfile(input.name(), input.email(),
                input.description(), new LinkedHashSet<>(input.tags()));
        return save(profile);
    }

    public CustomerProfileResponse replace(long id, CustomerProfileReplaceRequest input) {
        checks.body(input);
        var profile = requireCustomerProfile(id);
        checkEmailAvailable(input.email(), id);
        profile.update(input.name(), input.email(),
                input.description(), new LinkedHashSet<>(input.tags()));
        return save(profile);
    }

    public CustomerProfileResponse patch(long id, CustomerProfilePatchRequest input) {
        checks.body(input);
        var profile = requireCustomerProfile(id);
        if (input.getEmail() != null) {
            checkEmailAvailable(input.getEmail(), id);
        }
        profile.update(
                input.getName() == null ? profile.getName() : input.getName(),
                input.getEmail() == null ? profile.getEmail() : input.getEmail(),
                input.getDescription() == null ? profile.getDescription() : input.getDescription(),
                input.getTags() == null ? profile.getTags() : new LinkedHashSet<>(input.getTags()));
        return save(profile);
    }

    private CustomerProfile requireCustomerProfile(long id) {
        checks.positiveId(id);
        return repository.findById(id).orElseThrow(() -> new CustomerProfileNotFoundException(id));
    }

    private void checkEmailAvailable(String email, Long currentId) {
        var match = repository.findByEmailIgnoreCase(email);
        if (match.isPresent() && !match.get().getId().equals(currentId)) {
            throw new DuplicateCustomerProfileEmailException();
        }
    }

    private CustomerProfileResponse save(CustomerProfile profile) {
        // The database constraint still protects concurrent writes after the lookup.
        try {
            return response(repository.saveAndFlush(profile));
        } catch (DataIntegrityViolationException ex) {
            // H2 reports unique-key violations with SQLState 23505.
            if (ex.getMostSpecificCause() instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
                throw new DuplicateCustomerProfileEmailException(ex);
            }
            throw ex;
        }
    }

    private CustomerProfileResponse response(CustomerProfile profile) {
        return new CustomerProfileResponse(profile.getId(), profile.getName(), profile.getEmail(),
                profile.getDescription(), List.copyOf(profile.getTags()));
    }
}
