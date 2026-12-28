package edu.sst.homerepairservicehub.dto;

import java.util.List;

public record RepairRequestResponse(
        long id, long customerId, String title, String description, List<String> tags) {}
