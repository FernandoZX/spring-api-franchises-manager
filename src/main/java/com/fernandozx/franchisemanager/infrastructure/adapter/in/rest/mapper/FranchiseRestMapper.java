package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.mapper;

import com.fernandozx.franchisemanager.domain.model.Franchise;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto.FranchiseRequest;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto.FranchiseResponse;
import org.springframework.stereotype.Component;

@Component
public class FranchiseRestMapper {

    public Franchise toDto(FranchiseRequest request) {
        return Franchise.builder()
                .name(request.name())
                .build();
    }

    public FranchiseResponse toResponse(Franchise franchise) {
        return new FranchiseResponse(franchise.getId(), franchise.getName());
    }
}
