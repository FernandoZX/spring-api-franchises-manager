package com.fernandozx.franchisemanager.application.port.out;

import com.fernandozx.franchisemanager.domain.model.Franchise;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FranchiseRepositoryPort {
    Franchise save(Franchise franchise);
    Franchise update(UUID id, Franchise franchise);
    List<Franchise> findAll();
    Optional<Franchise> findById(UUID id);
    boolean delete(UUID id);
}
