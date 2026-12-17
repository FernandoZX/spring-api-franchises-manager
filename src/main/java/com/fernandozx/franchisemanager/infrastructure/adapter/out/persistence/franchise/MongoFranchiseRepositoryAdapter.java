package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.franchise;

import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.FranchiseAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.model.Franchise;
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
 * Adaptador de persistencia de franquicias sobre MongoDB reactivo. Traduce el error de clave duplicada
 * del índice único de {@code name} a {@code FranchiseAlreadyExistsException}.
 */
@Repository
@RequiredArgsConstructor
public class MongoFranchiseRepositoryAdapter implements FranchiseRepositoryPort {

    private final SpringDataFranchiseRepository springDataFranchiseRepository;
    private final FranchisePersistenceMapper franchisePersistenceMapper;
    private final ReactiveMongoTemplate mongoTemplate;

    @Override
    public Mono<Franchise> create(Franchise franchise) {
        // insert (no save): crear nunca debe reemplazar un documento existente
        return springDataFranchiseRepository.insert(franchisePersistenceMapper.toDocument(franchise))
                .map(franchisePersistenceMapper::toDomain)
                .onErrorMap(DuplicateKeyException.class, ex -> alreadyExists(franchise.name()));
    }

    @Override
    public Flux<Franchise> findAll(int page, int size) {
        // Orden por nombre (índice único): sin orden explícito, Mongo puede repetir o saltar documentos entre páginas
        Pageable pageable = PageRequest.of(page, size, Sort.by("name").and(Sort.by("_id")));
        return springDataFranchiseRepository.findAllBy(pageable)
                .map(franchisePersistenceMapper::toDomain);
    }

    @Override
    public Flux<Franchise> findAll() {
        return springDataFranchiseRepository.findAll()
                .map(franchisePersistenceMapper::toDomain);
    }

    @Override
    public Mono<Franchise> findById(UUID id) {
        return springDataFranchiseRepository.findById(id)
                .map(franchisePersistenceMapper::toDomain);
    }

    /** Cambia solo {@code name} y devuelve el documento ya actualizado; vacío si no existe. */
    @Override
    public Mono<Franchise> updateName(UUID id, String name) {
        return mongoTemplate.findAndModify(
                        Query.query(Criteria.where("_id").is(id)),
                        new Update().set("name", name),
                        FindAndModifyOptions.options().returnNew(true),
                        FranchiseDocument.class)
                .map(franchisePersistenceMapper::toDomain)
                .onErrorMap(DuplicateKeyException.class, ex -> alreadyExists(name));
    }

    /** Suma {@code delta} a {@code branchCount} y devuelve el documento ya actualizado; vacío si no existe. */
    @Override
    public Mono<Franchise> incrementBranchCount(UUID franchiseId, int delta) {
        return mongoTemplate.findAndModify(
                        Query.query(Criteria.where("_id").is(franchiseId)),
                        new Update().inc("branchCount", delta),
                        FindAndModifyOptions.options().returnNew(true),
                        FranchiseDocument.class)
                .map(franchisePersistenceMapper::toDomain);
    }

    /** Borra la franquicia solo si {@code branchCount} es 0 y la devuelve; vacío si no existe o tiene sucursales. */
    @Override
    public Mono<Franchise> deleteIfHasNoBranches(UUID franchiseId) {
        return mongoTemplate.findAndRemove(
                        Query.query(Criteria.where("_id").is(franchiseId).and("branchCount").is(0)),
                        FranchiseDocument.class)
                .map(franchisePersistenceMapper::toDomain);
    }

    /** Excepción de dominio para un nombre de franquicia repetido. */
    private FranchiseAlreadyExistsException alreadyExists(String name) {
        return new FranchiseAlreadyExistsException("Franchise with name '" + name + "' already exists");
    }
}
