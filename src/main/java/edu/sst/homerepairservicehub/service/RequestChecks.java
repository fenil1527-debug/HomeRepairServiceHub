package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.exception.InvalidRequestException;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;

@Component
class RequestChecks {
    private final Validator validator;

    RequestChecks(Validator validator) {
        this.validator = validator;
    }

    void body(Object input) {
        if (input == null) {
            throw new InvalidRequestException("Request body is required");
        }
        var violations = validator.validate(input);
        if (!violations.isEmpty()) {
            var violation = violations.iterator().next();
            throw new InvalidRequestException(violation.getPropertyPath() + " " + violation.getMessage());
        }
    }

    void positiveId(long id) {
        if (id <= 0) {
            throw new InvalidRequestException("ID must be positive");
        }
    }

    String tag(String value) {
        if (value == null || value.isBlank() || value.strip().length() > 40) {
            throw new InvalidRequestException("Tag must be 1 to 40 characters");
        }
        return value.strip();
    }
}
