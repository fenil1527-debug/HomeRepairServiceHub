package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class RepairRequestService {
    private final RepairRequestRepository repository;
    private final CustomerProfileRepository profiles;

    public RepairRequestService(RepairRequestRepository repository, CustomerProfileRepository profiles) {
        this.repository = repository;
        this.profiles = profiles;
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> findAll(Pageable pageable) {
        return repository.findAll(pageable).map(this::response).getContent();
    }

    @Transactional(readOnly = true)
    public RepairRequestResponse findById(long id) {
        return response(requireRepairRequest(id));
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> searchByTag(String tag, Pageable pageable) {
        return repository.findDistinctByTag(tag, pageable).stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> findByOwnerId(long ownerId, Pageable pageable) {
        owner(ownerId);
        return repository.findByOwner_Id(ownerId, pageable).stream().map(this::response).toList();
    }

    public RepairRequestResponse create(RepairRequestCreateRequest input) {
        var listing = new RepairRequest(owner(input.customerId()), input.title(),
                input.description(), new LinkedHashSet<>(input.tags()));
        return response(repository.save(listing));
    }

    public RepairRequestResponse replace(long id, RepairRequestReplaceRequest input) {
        var listing = requireRepairRequest(id);
        listing.update(input.title(), owner(input.customerId()),
                input.description(), new LinkedHashSet<>(input.tags()));
        return response(listing);
    }

    public RepairRequestResponse patch(long id, RepairRequestPatchRequest input) {
        var listing = requireRepairRequest(id);
        listing.update(
                input.getTitle() == null ? listing.getTitle() : input.getTitle(),
                input.getCustomerId() == null ? listing.getOwner() : owner(input.getCustomerId()),
                input.getDescription() == null ? listing.getDescription() : input.getDescription(),
                input.getTags() == null ? listing.getTags() : new LinkedHashSet<>(input.getTags()));
        return response(listing);
    }

    private RepairRequest requireRepairRequest(long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Repair request not found"));
    }

    private CustomerProfile owner(long id) {
        return profiles.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer profile not found"));
    }

    private RepairRequestResponse response(RepairRequest listing) {
        return new RepairRequestResponse(listing.getId(), listing.getOwner().getId(), listing.getTitle(),
                listing.getDescription(), List.copyOf(listing.getTags()));
    }
}
