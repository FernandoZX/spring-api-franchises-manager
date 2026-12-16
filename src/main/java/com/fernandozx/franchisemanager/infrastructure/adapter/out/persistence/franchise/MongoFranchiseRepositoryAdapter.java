package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.franchise;

import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.FranchiseAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.model.Franchise;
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
 * Adaptador de persistencia de franquicias sobre MongoDB reactivo. Traduce el error de clave duplicada
 * del índice único de {@code name} a {@code FranchiseAlreadyExistsException}.
 */
@Repository
@RequiredArgsConstructor
public class MongoFranchiseRepositoryAdapter implements FranchiseRepositoryPort {

    private final SpringDataFranchiseRepository springDataFranchiseRepository;
    private final FranchisePersistenceMapper franchisePersistenceMapper;

    @Override
    public Mono<Franchise> create(Franchise franchise) {
        // insert (no save): crear nunca debe reemplazar un documento existente
        return springDataFranchiseRepository.insert(franchisePersistenceMapper.toDocument(franchise))
                .map(franchisePersistenceMapper::toDomain)
                .onErrorMap(DuplicateKeyException.class, ex -> alreadyExists(franchise.getName()));
    }

    @Override
    public Mono<Franchise> save(Franchise franchise) {
        return springDataFranchiseRepository.save(franchisePersistenceMapper.toDocument(franchise))
                .map(franchisePersistenceMapper::toDomain)
                .onErrorMap(DuplicateKeyException.class, ex -> alreadyExists(franchise.getName()));
    }

    @Override
    public Flux<Franchise> findAll(int page, int size) {
        // Orden por nombre (índice único): sin orden explícito, Mongo puede repetir o saltar documentos entre páginas
        Pageable pageable = PageRequest.of(page, size, Sort.by("name"));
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

    @Override
    public Mono<Boolean> deleteById(UUID id) {
        return springDataFranchiseRepository.removeById(id)
                .map(deleted -> deleted > 0);
    }

    /** Excepción de dominio para un nombre de franquicia repetido. */
    private FranchiseAlreadyExistsException alreadyExists(String name) {
        return new FranchiseAlreadyExistsException("Franchise with name '" + name + "' already exists");
    }
}
