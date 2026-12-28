package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class CustomerProfileService {
    private final CustomerProfileRepository repository;

    public CustomerProfileService(CustomerProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<CustomerProfileResponse> findAll(Pageable pageable) {
        return repository.findAll(pageable).map(this::response).getContent();
    }

    @Transactional(readOnly = true)
    public CustomerProfileResponse findById(long id) {
        return response(requireCustomerProfile(id));
    }

    @Transactional(readOnly = true)
    public List<CustomerProfileResponse> searchByTag(String tag, Pageable pageable) {
        return repository.findDistinctByTag(tag, pageable).stream().map(this::response).toList();
    }

    public CustomerProfileResponse create(CustomerProfileCreateRequest input) {
        var profile = new CustomerProfile(input.name(), input.email(),
                input.description(), new LinkedHashSet<>(input.tags()));
        return save(profile);
    }

    public CustomerProfileResponse replace(long id, CustomerProfileReplaceRequest input) {
        var profile = requireCustomerProfile(id);
        profile.update(input.name(), input.email(),
                input.description(), new LinkedHashSet<>(input.tags()));
        return save(profile);
    }

    public CustomerProfileResponse patch(long id, CustomerProfilePatchRequest input) {
        var profile = requireCustomerProfile(id);
        profile.update(
                input.getName() == null ? profile.getName() : input.getName(),
                input.getEmail() == null ? profile.getEmail() : input.getEmail(),
                input.getDescription() == null ? profile.getDescription() : input.getDescription(),
                input.getTags() == null ? profile.getTags() : new LinkedHashSet<>(input.getTags()));
        return save(profile);
    }

    private CustomerProfile requireCustomerProfile(long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer profile not found"));
    }

    private CustomerProfileResponse save(CustomerProfile profile) {
        try {
            return response(repository.saveAndFlush(profile));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use", ex);
        }
    }

    private CustomerProfileResponse response(CustomerProfile profile) {
        return new CustomerProfileResponse(profile.getId(), profile.getName(), profile.getEmail(),
                profile.getDescription(), List.copyOf(profile.getTags()));
    }
}
