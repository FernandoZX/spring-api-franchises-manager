package com.fernandozx.franchisemanager.application.port.in.product;

import com.fernandozx.franchisemanager.domain.model.FranchiseBranchTopProduct;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface GetTopStockProductsUseCase {

    /**
     * La franquicia con todas sus sucursales (por nombre), cada una con todos sus productos de mayor a
     * menor stock (empate: por nombre). Una sucursal sin productos sale con la lista vacía.
     * Emite {@code FranchiseNotFoundException} si la franquicia no existe.
     */
    Mono<FranchiseBranchTopProduct> getTopStockProductsByFranchise(UUID franchiseId);

    /**
     * Una página de franquicias (orden por nombre), cada una con todas sus sucursales y, en cada sucursal,
     * todos sus productos de mayor a menor stock. Una franquicia sin sucursales sale con la lista vacía.
     */
    Flux<FranchiseBranchTopProduct> getTopStockProducts(int page, int size);
}
