package com.fernandozx.franchisemanager.application.port.in.product;

import com.fernandozx.franchisemanager.domain.model.BranchTopProduct;
import reactor.core.publisher.Flux;

import java.util.UUID;

public interface GetTopStockProductsUseCase {

    /**
     * Por cada sucursal de la franquicia, el producto con más stock (empate: el primero por nombre).
     * Las sucursales sin productos no aparecen. Emite {@code FranchiseNotFoundException} si la franquicia no existe.
     */
    Flux<BranchTopProduct> getTopStockProductsByFranchise(UUID franchiseId);
}
