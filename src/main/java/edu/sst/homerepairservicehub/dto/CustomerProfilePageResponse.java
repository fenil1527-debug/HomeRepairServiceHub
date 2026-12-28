package edu.sst.homerepairservicehub.dto;

import java.util.List;
import org.springframework.data.domain.Page;

public record CustomerProfilePageResponse(
        List<CustomerProfileResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last) {

    public static CustomerProfilePageResponse from(Page<CustomerProfileResponse> result) {
        boolean noMatches = result.getTotalElements() == 0;
        return new CustomerProfilePageResponse(
                result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages(),
                noMatches || result.isFirst(), result.getNumber() >= result.getTotalPages() - 1);
    }
}
