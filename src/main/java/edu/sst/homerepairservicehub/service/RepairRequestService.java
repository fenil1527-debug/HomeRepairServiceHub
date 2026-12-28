package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPageResponse;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.exception.CustomerProfileNotFoundException;
import edu.sst.homerepairservicehub.exception.RepairRequestNotFoundException;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class RepairRequestService {
    private final RequestChecks checks;
    private final RepairRequestRepository repository;
    private final CustomerProfileRepository profiles;

    public RepairRequestService(RepairRequestRepository repository, CustomerProfileRepository profiles,
            RequestChecks checks) {
        this.checks = checks;
        this.repository = repository;
        this.profiles = profiles;
    }

    @Transactional(readOnly = true)
    public RepairRequestPageResponse findAll(Pageable pageable) {
        return RepairRequestPageResponse.from(
                PageQuery.fetch(pageable, repository::findAll).map(this::response));
    }

    @Transactional(readOnly = true)
    public RepairRequestResponse findById(long id) {
        return response(requireRepairRequest(id));
    }

    @Transactional(readOnly = true)
    public RepairRequestPageResponse searchByTag(String tag, Pageable pageable) {
        String normalizedTag = checks.tag(tag);
        return RepairRequestPageResponse.from(
                PageQuery.fetch(pageable, p -> repository.findDistinctByTag(normalizedTag, p)).map(this::response));
    }

    @Transactional(readOnly = true)
    public RepairRequestPageResponse findByOwnerId(long ownerId, Pageable pageable) {
        owner(ownerId);
        return RepairRequestPageResponse.from(
                PageQuery.fetch(pageable, p -> repository.findByOwner_Id(ownerId, p)).map(this::response));
    }

    public RepairRequestResponse create(RepairRequestCreateRequest input) {
        checks.body(input);
        var listing = new RepairRequest(owner(input.customerId()), input.title(),
                input.description(), new LinkedHashSet<>(input.tags()));
        return response(repository.save(listing));
    }

    public RepairRequestResponse replace(long id, RepairRequestReplaceRequest input) {
        checks.body(input);
        var listing = requireRepairRequest(id);
        listing.update(input.title(), owner(input.customerId()),
                input.description(), new LinkedHashSet<>(input.tags()));
        return response(listing);
    }

    public RepairRequestResponse patch(long id, RepairRequestPatchRequest input) {
        checks.body(input);
        var listing = requireRepairRequest(id);
        listing.update(
                input.getTitle() == null ? listing.getTitle() : input.getTitle(),
                input.getCustomerId() == null ? listing.getOwner() : owner(input.getCustomerId()),
                input.getDescription() == null ? listing.getDescription() : input.getDescription(),
                input.getTags() == null ? listing.getTags() : new LinkedHashSet<>(input.getTags()));
        return response(listing);
    }

    private RepairRequest requireRepairRequest(long id) {
        checks.positiveId(id);
        return repository.findById(id).orElseThrow(() -> new RepairRequestNotFoundException(id));
    }

    private CustomerProfile owner(long id) {
        checks.positiveId(id);
        return profiles.findById(id).orElseThrow(() -> new CustomerProfileNotFoundException(id));
    }

    private RepairRequestResponse response(RepairRequest listing) {
        return new RepairRequestResponse(listing.getId(), listing.getOwner().getId(), listing.getTitle(),
                listing.getDescription(), List.copyOf(listing.getTags()));
    }
}
