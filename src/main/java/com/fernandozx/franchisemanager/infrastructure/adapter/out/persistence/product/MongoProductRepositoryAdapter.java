package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.product;

import com.fernandozx.franchisemanager.application.port.out.ProductRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.ProductAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.model.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Adaptador de persistencia de productos sobre MongoDB reactivo. Traduce el error de clave duplicada del
 * índice único {@code {branchId, name}} a {@code ProductAlreadyExistsException}.
 */
@Repository
@RequiredArgsConstructor
public class MongoProductRepositoryAdapter implements ProductRepositoryPort {

    private final SpringDataProductRepository springDataProductRepository;
    private final ProductPersistenceMapper productPersistenceMapper;

    @Override
    public Mono<Product> create(Product product) {
        // insert (no save): crear nunca debe reemplazar un documento existente
        return springDataProductRepository.insert(productPersistenceMapper.toDocument(product))
                .map(productPersistenceMapper::toDomain)
                .onErrorMap(DuplicateKeyException.class, ex -> alreadyExists(product));
    }

    @Override
    public Mono<Product> save(Product product) {
        return springDataProductRepository.save(productPersistenceMapper.toDocument(product))
                .map(productPersistenceMapper::toDomain)
                .onErrorMap(DuplicateKeyException.class, ex -> alreadyExists(product));
    }

    @Override
    public Flux<Product> findAll() {
        return springDataProductRepository.findAll()
                .map(productPersistenceMapper::toDomain);
    }

    @Override
    public Flux<Product> findByBranchId(UUID branchId) {
        return springDataProductRepository.findByBranchIdOrderByNameAsc(branchId)
                .map(productPersistenceMapper::toDomain);
    }

    @Override
    public Flux<Product> findByBranchId(UUID branchId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("name"));
        return springDataProductRepository.findByBranchIdOrderByNameAsc(branchId, pageable)
                .map(productPersistenceMapper::toDomain);
    }

    @Override
    public Mono<Boolean> existsByBranchId(UUID branchId) {
        return springDataProductRepository.existsByBranchId(branchId);
    }

    @Override
    public Flux<Product> findByBranchIdOrderByStockDesc(UUID branchId) {
        return springDataProductRepository.findByBranchIdOrderByStockDescNameAsc(branchId)
                .map(productPersistenceMapper::toDomain);
    }

    @Override
    public Mono<Product> findById(UUID id) {
        return springDataProductRepository.findById(id)
                .map(productPersistenceMapper::toDomain);
    }

    @Override
    public Mono<Boolean> delete(UUID id) {
        return springDataProductRepository.removeById(id)
                .map(deleted -> deleted > 0);
    }

    /** Excepción de dominio para un nombre repetido; el índice único es {@code {branchId, name}}, así que el duplicado es por sucursal y no global. */
    private ProductAlreadyExistsException alreadyExists(Product product) {
        return new ProductAlreadyExistsException("Product with name '" + product.getName()
                + "' already exists in branch " + product.getBranchId());
    }
}
