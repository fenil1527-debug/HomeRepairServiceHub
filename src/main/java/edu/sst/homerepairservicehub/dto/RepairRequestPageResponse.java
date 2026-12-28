package edu.sst.homerepairservicehub.dto;

import java.util.List;
import org.springframework.data.domain.Page;

public record RepairRequestPageResponse(
        List<RepairRequestResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last) {

    public static RepairRequestPageResponse from(Page<RepairRequestResponse> result) {
        boolean noMatches = result.getTotalElements() == 0;
        return new RepairRequestPageResponse(
                result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages(),
                noMatches || result.isFirst(), result.getNumber() >= result.getTotalPages() - 1);
    }
}
