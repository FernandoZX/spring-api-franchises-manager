package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.mapper;

import com.fernandozx.franchisemanager.domain.model.Franchise;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto.FranchiseRequest;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto.FranchiseResponse;
import org.springframework.stereotype.Component;

/** Convierte entre los DTO REST de franquicias y el modelo de dominio. */
@Component
public class FranchiseRestMapper {

    /** DTO de petición a franquicia de dominio (el id lo genera el caso de uso). */
    public Franchise toDomain(FranchiseRequest request) {
        return Franchise.builder()
                .name(request.name().strip())
                .build();
    }

    /** Franquicia de dominio a DTO de respuesta. */
    public FranchiseResponse toResponse(Franchise franchise) {
        return new FranchiseResponse(franchise.id(), franchise.name());
    }
}
