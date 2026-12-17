package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.branch;

import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.BranchAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.model.Branch;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Adaptador de persistencia de sucursales sobre MongoDB reactivo. Traduce el error de clave duplicada del
 * índice único {@code {franchiseId, name}} a {@code BranchAlreadyExistsException}.
 */
@Repository
@RequiredArgsConstructor
public class MongoBranchRepositoryAdapter implements BranchRepositoryPort {

    private final SpringDataBranchRepository springDataBranchRepository;
    private final BranchPersistenceMapper branchPersistenceMapper;
    private final ReactiveMongoTemplate mongoTemplate;

    @Override
    public Mono<Branch> create(Branch branch) {
        // insert (no save): crear nunca debe reemplazar un documento existente
        return springDataBranchRepository.insert(branchPersistenceMapper.toDocument(branch))
                .map(branchPersistenceMapper::toDomain)
                .onErrorMap(DuplicateKeyException.class, ex -> new BranchAlreadyExistsException(
                        "Branch with name '" + branch.name() + "' already exists in franchise "
                                + branch.franchiseId()));
    }

    @Override
    public Flux<Branch> findByFranchiseId(UUID franchiseId) {
        return springDataBranchRepository.findByFranchiseIdOrderByNameAsc(franchiseId)
                .map(branchPersistenceMapper::toDomain);
    }

    @Override
    public Flux<Branch> findByFranchiseId(UUID franchiseId, int page, int size) {
        // El orden se define solo aquí: por nombre y, a igualdad, por id (estable entre páginas)
        Pageable pageable = PageRequest.of(page, size, Sort.by("name").and(Sort.by("_id")));
        return springDataBranchRepository.findByFranchiseId(franchiseId, pageable)
                .map(branchPersistenceMapper::toDomain);
    }

    @Override
    public Mono<Branch> findById(UUID id) {
        return springDataBranchRepository.findById(id)
                .map(branchPersistenceMapper::toDomain);
    }

    /** Cambia solo {@code name} y devuelve el documento ya actualizado; vacío si no existe. */
    @Override
    public Mono<Branch> updateName(UUID id, String name) {
        return mongoTemplate.findAndModify(
                        Query.query(Criteria.where("_id").is(id)),
                        new Update().set("name", name),
                        FindAndModifyOptions.options().returnNew(true),
                        BranchDocument.class)
                .map(branchPersistenceMapper::toDomain)
                .onErrorMap(DuplicateKeyException.class, ex -> new BranchAlreadyExistsException(
                        "Branch with name '" + name + "' already exists in its franchise"));
    }

    @Override
    public Mono<Branch> incrementProductCount(UUID branchId, int delta) {
        return mongoTemplate.findAndModify(
                        Query.query(Criteria.where("_id").is(branchId)),
                        new Update().inc("productCount", delta),
                        FindAndModifyOptions.options().returnNew(true),
                        BranchDocument.class)
                .map(branchPersistenceMapper::toDomain);
    }

    @Override
    public Mono<Branch> deleteIfHasNoProducts(UUID branchId) {
        return mongoTemplate.findAndRemove(
                        Query.query(Criteria.where("_id").is(branchId).and("productCount").is(0)),
                        BranchDocument.class)
                .map(branchPersistenceMapper::toDomain);
    }
}
