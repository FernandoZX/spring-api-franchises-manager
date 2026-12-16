package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto;

import java.util.UUID;

public record FranchiseResponse(
        UUID id,
        String name
) {
}
