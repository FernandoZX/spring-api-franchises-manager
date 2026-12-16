package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.mapper;

import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto.BranchRequest;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto.BranchResponse;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Convierte entre los DTO REST de sucursales y el modelo de dominio. */
@Component
public class BranchRestMapper {

    /** Para crear: la franquicia sale de la ruta, nunca del cuerpo. */
    public Branch toDomain(UUID franchiseId, BranchRequest request) {
        return Branch.builder()
                .franchiseId(franchiseId)
                .name(request.name())
                .build();
    }

    /** Para actualizar: solo el nombre es editable; el servicio conserva id y franquicia. */
    public Branch toDomain(BranchRequest request) {
        return Branch.builder()
                .name(request.name())
                .build();
    }

    /** Sucursal de dominio a DTO de respuesta. */
    public BranchResponse toResponse(Branch branch) {
        return new BranchResponse(branch.getId(), branch.getFranchiseId(), branch.getName());
    }
}
