package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.branch;

import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.domain.model.Branch;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Adaptador de persistencia de sucursales sobre MongoDB reactivo. */
@Repository
@RequiredArgsConstructor
public class MongoBranchRepositoryAdapter implements BranchRepositoryPort {

    private final SpringDataBranchRepository springDataBranchRepository;
    private final BranchPersistenceMapper branchPersistenceMapper;

    @Override
    public Mono<Branch> create(Branch branch) {
        // insert (no save): crear nunca debe reemplazar un documento existente
        return springDataBranchRepository.insert(branchPersistenceMapper.toDocument(branch))
                .map(branchPersistenceMapper::toDomain);
    }

    @Override
    public Mono<Branch> save(Branch branch) {
        return springDataBranchRepository.save(branchPersistenceMapper.toDocument(branch))
                .map(branchPersistenceMapper::toDomain);
    }

    @Override
    public Flux<Branch> findAll() {
        return springDataBranchRepository.findAll()
                .map(branchPersistenceMapper::toDomain);
    }

    @Override
    public Flux<Branch> findByFranchiseId(UUID franchiseId) {
        return springDataBranchRepository.findByFranchiseIdOrderByNameAsc(franchiseId)
                .map(branchPersistenceMapper::toDomain);
    }

    @Override
    public Flux<Branch> findByFranchiseId(UUID franchiseId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("name"));
        return springDataBranchRepository.findByFranchiseIdOrderByNameAsc(franchiseId, pageable)
                .map(branchPersistenceMapper::toDomain);
    }

    @Override
    public Mono<Boolean> existsByFranchiseId(UUID franchiseId) {
        return springDataBranchRepository.existsByFranchiseId(franchiseId);
    }

    @Override
    public Mono<Branch> findById(UUID id) {
        return springDataBranchRepository.findById(id)
                .map(branchPersistenceMapper::toDomain);
    }

    @Override
    public Mono<Boolean> delete(UUID id) {
        return springDataBranchRepository.removeById(id)
                .map(deleted -> deleted > 0);
    }
}
