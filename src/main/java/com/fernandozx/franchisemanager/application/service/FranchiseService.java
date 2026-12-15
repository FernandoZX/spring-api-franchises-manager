package com.fernandozx.franchisemanager.application.service;

import com.fernandozx.franchisemanager.application.port.in.franchise.*;
import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.FranchiseNotFoundException;
import com.fernandozx.franchisemanager.domain.model.Franchise;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
public class FranchiseService implements CreateFranchiseUseCase, UpdateFranchiseUseCase,
                                         ListFranchiseUseCase, GetFranchiseUseCase, DeleteFranchiseUseCase {

    private final FranchiseRepositoryPort franchiseRepositoryPort;


    @Override
    public Franchise createFranchise(Franchise franchise) {
        return franchiseRepositoryPort.save(franchise);
    }

    @Override
    public boolean deleteFranchise(UUID id) {
        return franchiseRepositoryPort.delete(id);
    }

    @Override
    public Franchise getFranchise(UUID id) {
        return franchiseRepositoryPort.findById(id).orElseThrow(()->new FranchiseNotFoundException(id));
    }

    @Override
    public List<Franchise> getFranchises() {
        return franchiseRepositoryPort.findAll();
    }

    @Override
    public Franchise updateFranchise(UUID id, Franchise franchise) {
        return franchiseRepositoryPort.update(id, franchise);
    }
}
