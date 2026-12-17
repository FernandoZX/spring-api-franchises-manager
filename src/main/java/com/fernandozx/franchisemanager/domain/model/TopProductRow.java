package com.fernandozx.franchisemanager.domain.model;

import java.util.UUID;

public record TopProductRow(UUID branchId, UUID productId, String productName, int stock) {
}
