package com.fernandozx.franchisemanager.application.port.in.product;

import java.util.UUID;

public interface DeleteProductUseCase {
    boolean deleteProduct(UUID id);
}
