package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest;

import com.fernandozx.franchisemanager.application.port.in.branch.*;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto.BranchRequest;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto.BranchResponse;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.mapper.BranchRestMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Crear y listar cuelgan de la franquicia ({@code /franchises/{franchiseId}/branches});
 * leer, renombrar y borrar operan sobre la sucursal por su id ({@code /branches/{id}}).
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class BranchController {

    private final CreateBranchUseCase createBranchUseCase;
    private final UpdateBranchUseCase updateBranchUseCase;
    private final DeleteBranchUseCase deleteBranchUseCase;
    private final GetBranchUseCase getBranchUseCase;
    private final ListBranchUseCase listBranchUseCase;
    private final BranchRestMapper branchRestMapper;

    @PostMapping("/franchises/{franchiseId}/branches")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<BranchResponse> create(@PathVariable UUID franchiseId,
                                       @Valid @RequestBody BranchRequest request) {
        return createBranchUseCase.createBranch(branchRestMapper.toDomain(franchiseId, request))
                .map(branchRestMapper::toResponse);
    }

    @GetMapping("/franchises/{franchiseId}/branches")
    public Flux<BranchResponse> listByFranchise(@PathVariable UUID franchiseId) {
        return listBranchUseCase.getBranchesByFranchise(franchiseId)
                .map(branchRestMapper::toResponse);
    }

    @DeleteMapping("/franchises/{franchiseId}/branches/{branchId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deleteFromFranchise(@PathVariable UUID franchiseId, @PathVariable UUID branchId) {
        return deleteBranchUseCase.deleteBranchFromFranchise(franchiseId, branchId);
    }

    @GetMapping("/branches/{id}")
    public Mono<BranchResponse> get(@PathVariable UUID id) {
        return getBranchUseCase.getBranch(id)
                .map(branchRestMapper::toResponse);
    }

    @PutMapping("/branches/{id}")
    public Mono<BranchResponse> update(@PathVariable UUID id,
                                       @Valid @RequestBody BranchRequest request) {
        return updateBranchUseCase.updateBranch(id, branchRestMapper.toDomain(request))
                .map(branchRestMapper::toResponse);
    }

    @DeleteMapping("/branches/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> delete(@PathVariable UUID id) {
        return deleteBranchUseCase.deleteBranch(id);
    }
}
