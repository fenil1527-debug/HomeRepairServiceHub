package edu.sst.homerepairservicehub.controller;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/listings")
public class RepairRequestController {
    public record RepairRequestResponse(long id, long customerId, String title, String description, List<String> tags) {}

    @GetMapping
    public List<RepairRequestResponse> findAll() {
        return List.of(new RepairRequestResponse(
                1L, 1L, "Leaking kitchen tap", "Kitchen tap leaks at the base",
                List.of("plumbing")));
    }
}
