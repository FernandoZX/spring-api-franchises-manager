package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto;

import jakarta.validation.constraints.NotBlank;

public record FranchiseRequest(
        @NotBlank(message = "name is required")
        String name
) {
}
