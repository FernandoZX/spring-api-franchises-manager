package com.fernandozx.franchisemanager.application.service;

import com.fernandozx.franchisemanager.application.port.in.product.GetTopStockProductsUseCase;
import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.ProductRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.FranchiseNotFoundException;
import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.domain.model.Franchise;
import com.fernandozx.franchisemanager.domain.model.FranchiseBranchTopProduct;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Arma el listado de productos por sucursal de mayor a menor stock. Consulta la franquicia, sus
 * sucursales y, por cada una, sus productos ya ordenados por el repositorio.
 */
@RequiredArgsConstructor
public class TopStockProductService implements GetTopStockProductsUseCase {

    private final FranchiseRepositoryPort franchiseRepositoryPort;
    private final BranchRepositoryPort branchRepositoryPort;
    private final ProductRepositoryPort productRepositoryPort;

    /** {@inheritDoc} */
    @Override
    public Mono<FranchiseBranchTopProduct> getTopStockProductsByFranchise(UUID franchiseId) {
        return Mono.defer(() -> franchiseRepositoryPort.findById(franchiseId))
                .switchIfEmpty(Mono.error(() -> new FranchiseNotFoundException(franchiseId)))
                .flatMap(this::withProducts);
    }

    /** {@inheritDoc} */
    @Override
    public Flux<FranchiseBranchTopProduct> getTopStockProducts(int page, int size) {
        // concatMap conserva el orden por nombre de la página de franquicias
        return Flux.defer(() -> franchiseRepositoryPort.findAll(page, size))
                .concatMap(this::withProducts);
    }

    /** La franquicia con todas sus sucursales (por nombre), cada una con sus productos de mayor a menor stock. */
    private Mono<FranchiseBranchTopProduct> withProducts(Franchise franchise) {
        return branchesWithProducts(franchise)
                .collectList()
                .map(branches -> new FranchiseBranchTopProduct(Franchise.builder()
                        .id(franchise.getId())
                        .name(franchise.getName())
                        .branches(branches)
                        .build()));
    }

    /**
     * Una consulta por sucursal, en paralelo y conservando el orden de las sucursales.
     * Una sucursal sin productos sale con la lista vacía.
     */
    private Flux<Branch> branchesWithProducts(Franchise franchise) {
        return Flux.defer(() -> branchRepositoryPort.findByFranchiseId(franchise.getId()))
                .flatMapSequential(branch -> productRepositoryPort.findByBranchIdOrderByStockDesc(branch.getId())
                        .collectList()
                        .map(products -> Branch.builder()
                                .id(branch.getId())
                                .franchiseId(branch.getFranchiseId())
                                .name(branch.getName())
                                .products(products)
                                .build()));
    }
}
