package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerProfileService {
    private final CustomerProfileRepository repository;

    public CustomerProfileService(CustomerProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<CustomerProfileResponse> findAll() {
        return repository.findAll().stream()
                .map(profile -> new CustomerProfileResponse(
                        profile.getId(), profile.getName(), profile.getEmail(),
                        profile.getDescription(), List.copyOf(profile.getTags())))
                .toList();
    }
}
