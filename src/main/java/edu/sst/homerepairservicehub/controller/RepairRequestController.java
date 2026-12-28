package edu.sst.homerepairservicehub.controller;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPageResponse;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.service.RepairRequestService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/listings")
public class RepairRequestController {
    private final RepairRequestService service;

    public RepairRequestController(RepairRequestService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RepairRequestResponse create(@Valid @RequestBody RepairRequestCreateRequest input) {
        return service.create(input);
    }

    @GetMapping
    public RepairRequestPageResponse findAll(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return service.findAll(PageRequest.of(page, size));
    }

    @GetMapping("/{id}")
    public RepairRequestResponse findById(@PathVariable @Positive long id) {
        return service.findById(id);
    }

    @GetMapping("/search")
    public RepairRequestPageResponse searchByTag(
            @RequestParam String tag,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return service.searchByTag(tag, PageRequest.of(page, size));
    }

    @GetMapping("/by-owner/{ownerId}")
    public RepairRequestPageResponse findByOwnerId(
            @PathVariable @Positive long ownerId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return service.findByOwnerId(ownerId, PageRequest.of(page, size));
    }

    @PutMapping("/{id}")
    public RepairRequestResponse replace(@PathVariable @Positive long id,
            @Valid @RequestBody RepairRequestReplaceRequest input) {
        return service.replace(id, input);
    }

    @PatchMapping("/{id}")
    public RepairRequestResponse patch(@PathVariable @Positive long id,
            @Valid @RequestBody RepairRequestPatchRequest input) {
        return service.patch(id, input);
    }
}
