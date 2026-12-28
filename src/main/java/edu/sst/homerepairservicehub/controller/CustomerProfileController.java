package edu.sst.homerepairservicehub.controller;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePageResponse;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.service.CustomerProfileService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profiles")
public class CustomerProfileController {
    private final CustomerProfileService service;

    public CustomerProfileController(CustomerProfileService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerProfileResponse create(@Valid @RequestBody CustomerProfileCreateRequest input) {
        return service.create(input);
    }

    @GetMapping
    public CustomerProfilePageResponse findAll(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return service.findAll(PageRequest.of(page, size));
    }

    @GetMapping("/{id}")
    public CustomerProfileResponse findById(@PathVariable @Positive long id) {
        return service.findById(id);
    }

    @GetMapping("/search")
    public CustomerProfilePageResponse searchByTag(
            @RequestParam String tag,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return service.searchByTag(tag, PageRequest.of(page, size));
    }

    @PutMapping("/{id}")
    public CustomerProfileResponse replace(@PathVariable @Positive long id,
            @Valid @RequestBody CustomerProfileReplaceRequest input) {
        return service.replace(id, input);
    }

    @PatchMapping("/{id}")
    public CustomerProfileResponse patch(@PathVariable @Positive long id,
            @Valid @RequestBody CustomerProfilePatchRequest input) {
        return service.patch(id, input);
    }
}
