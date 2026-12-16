package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto;

import jakarta.validation.constraints.NotBlank;

public record BranchRequest(
        @NotBlank(message = "name is required")
        String name
) {
}
