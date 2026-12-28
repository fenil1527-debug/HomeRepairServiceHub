package edu.sst.homerepairservicehub.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public class RepairRequestPatchRequest {
    @Size(min = 2, max = 100)
    private String title;

    @Positive
    private Long customerId;

    @Size(min = 5, max = 1000)
    private String description;

    @Size(max = 10)
    private List<@NotBlank @Size(max = 40) String> tags;

    // Omitted fields stay null. Explicit JSON null fails during deserialization.
    @JsonSetter(nulls = Nulls.FAIL)
    public void setTitle(String title) {
        this.title = RequestText.trim(title);
    }

    public String getTitle() {
        return title;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public Long getCustomerId() {
        return customerId;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setDescription(String description) {
        this.description = RequestText.trim(description);
    }

    public String getDescription() {
        return description;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setTags(List<String> tags) {
        this.tags = RequestText.trimTags(tags);
    }

    public List<String> getTags() {
        return tags;
    }
}
