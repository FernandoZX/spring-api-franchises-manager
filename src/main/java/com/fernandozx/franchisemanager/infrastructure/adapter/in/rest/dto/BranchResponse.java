package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto;

import java.util.UUID;

public record BranchResponse(
        UUID id,
        UUID franchiseId,
        String name
) {
}
