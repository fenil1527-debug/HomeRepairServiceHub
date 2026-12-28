package edu.sst.homerepairservicehub.dto;

import java.util.List;

public record CustomerProfileResponse(
        long id, String name, String email, String description, List<String> tags) {}
