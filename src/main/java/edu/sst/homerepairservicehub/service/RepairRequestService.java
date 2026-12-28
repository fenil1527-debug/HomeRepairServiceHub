package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RepairRequestService {
    private final RepairRequestRepository repository;

    public RepairRequestService(RepairRequestRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> findAll() {
        return repository.findAll().stream()
                .map(request -> new RepairRequestResponse(
                        request.getId(), request.getOwner().getId(), request.getTitle(),
                        request.getDescription(), List.copyOf(request.getTags())))
                .toList();
    }
}
