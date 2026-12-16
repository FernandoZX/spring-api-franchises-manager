package com.fernandozx.franchisemanager.application.service;

import com.fernandozx.franchisemanager.application.port.in.product.GetTopStockProductsUseCase;
import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.ProductRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.FranchiseNotFoundException;
import com.fernandozx.franchisemanager.domain.model.BranchTopProduct;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RequiredArgsConstructor
public class TopStockProductService implements GetTopStockProductsUseCase {

    private final FranchiseRepositoryPort franchiseRepositoryPort;
    private final BranchRepositoryPort branchRepositoryPort;
    private final ProductRepositoryPort productRepositoryPort;

    @Override
    public Flux<BranchTopProduct> getTopStockProductsByFranchise(UUID franchiseId) {
        return Mono.defer(() -> franchiseRepositoryPort.findById(franchiseId))
                .switchIfEmpty(Mono.error(() -> new FranchiseNotFoundException(franchiseId)))
                .thenMany(Flux.defer(() -> branchRepositoryPort.findByFranchiseId(franchiseId)))
                // Una consulta por sucursal, en paralelo y conservando el orden de las sucursales;
                // una sucursal sin productos emite vacío y queda fuera del resultado
                .flatMapSequential(branch -> productRepositoryPort.findTopStockByBranchId(branch.getId())
                        .map(product -> new BranchTopProduct(branch, product)));
    }
}
