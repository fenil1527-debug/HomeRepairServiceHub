package edu.sst.homerepairservicehub.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public class CustomerProfilePatchRequest {
    @Size(min = 2, max = 100)
    private String name;

    @Email @Size(min = 1, max = 254)
    private String email;

    @Size(min = 5, max = 1000)
    private String description;

    @Size(max = 10)
    private List<@NotBlank @Size(max = 40) String> tags;

    // Omitted fields stay null. Explicit JSON null fails during deserialization.
    @JsonSetter(nulls = Nulls.FAIL)
    public void setName(String name) {
        this.name = RequestText.trim(name);
    }

    public String getName() {
        return name;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setEmail(String email) {
        this.email = RequestText.trim(email);
    }

    public String getEmail() {
        return email;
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
