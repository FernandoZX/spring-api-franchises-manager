package com.fernandozx.franchisemanager.domain.model;

import java.util.UUID;

public record BranchTopProduct(UUID branchId, String branchName,
                               UUID productId, String productName, int stock) {
}
