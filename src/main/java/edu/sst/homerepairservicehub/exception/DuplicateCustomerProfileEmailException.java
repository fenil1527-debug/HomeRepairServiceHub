package edu.sst.homerepairservicehub.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class DuplicateCustomerProfileEmailException extends RuntimeException {
    public DuplicateCustomerProfileEmailException() {
        this(null);
    }

    public DuplicateCustomerProfileEmailException(Throwable cause) {
        super("Contact email already belongs to another customer profile", cause);
    }
}
