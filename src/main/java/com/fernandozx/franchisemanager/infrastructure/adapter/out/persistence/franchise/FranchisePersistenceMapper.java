package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.franchise;

import com.fernandozx.franchisemanager.domain.model.Franchise;
import com.fernandozx.franchisemanager.infrastructure.adapter.out.mapper.PersistenceMapper;
import org.springframework.stereotype.Component;

/** Convierte entre {@code Franchise} y {@code FranchiseDocument}. Las sucursales no se persisten dentro de la franquicia. */
@Component
public class FranchisePersistenceMapper implements PersistenceMapper<Franchise, FranchiseDocument> {

    @Override
    public FranchiseDocument toDocument(Franchise franchise) {
        return FranchiseDocument.builder()
                .id(franchise.getId())
                .name(franchise.getName())
                .build();
    }

    @Override
    public Franchise toDomain(FranchiseDocument document) {
        return Franchise.builder()
                .id(document.getId())
                .name(document.getName())
                .build();
    }
}
