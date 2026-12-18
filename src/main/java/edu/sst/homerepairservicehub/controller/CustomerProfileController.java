package edu.sst.homerepairservicehub.controller;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profiles")
public class CustomerProfileController {
    public record CustomerProfileResponse(long id, String name, String email, String description, List<String> tags) {}

    @GetMapping
    public List<CustomerProfileResponse> findAll() {
        return List.of(new CustomerProfileResponse(
                1L, "Sam Patel", "sam@example.test", "Customer in North District",
                List.of("north-district")));
    }
}
