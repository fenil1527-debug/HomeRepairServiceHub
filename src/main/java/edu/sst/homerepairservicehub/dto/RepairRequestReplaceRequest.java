package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record RepairRequestReplaceRequest(
        @NotBlank @Size(min = 2, max = 100) String title,
        @NotNull @Positive Long customerId,
        @NotBlank @Size(min = 5, max = 1000) String description,
        @NotNull @Size(max = 10) List<@NotBlank @Size(max = 40) String> tags) {

    public RepairRequestReplaceRequest {
        title = RequestText.trim(title);
        description = RequestText.trim(description);
        tags = RequestText.trimTags(tags);
    }
}
