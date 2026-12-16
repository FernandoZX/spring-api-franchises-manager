package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest;

import com.fernandozx.franchisemanager.application.port.in.branch.*;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto.BranchRequest;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto.BranchResponse;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.mapper.BranchRestMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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

    /** Agrega una sucursal a la franquicia. Responde {@code 201}; {@code 404} si la franquicia no existe. */
    @PostMapping("/franchises/{franchiseId}/branches")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<BranchResponse> create(@PathVariable UUID franchiseId,
                                       @Valid @RequestBody BranchRequest request) {
        return createBranchUseCase.createBranch(branchRestMapper.toDomain(franchiseId, request))
                .map(branchRestMapper::toResponse);
    }

    /** Lista una página de las sucursales de la franquicia, por nombre. {@code 404} si la franquicia no existe. */
    @GetMapping("/franchises/{franchiseId}/branches")
    public Flux<BranchResponse> listByFranchise(@PathVariable UUID franchiseId,
                                                @RequestParam(defaultValue = "0") @Min(value = 0, message = "page cannot be negative") int page,
                                                @RequestParam(defaultValue = "20") @Min(value = 1, message = "size must be at least 1")
                                                    @Max(value = 100, message = "size cannot exceed 100") int size) {
        return listBranchUseCase.getBranchesByFranchise(franchiseId, page, size)
                .map(branchRestMapper::toResponse);
    }

    /** Elimina la sucursal exigiendo que sea de esa franquicia. {@code 404} si no coincide; {@code 409} si tiene productos. */
    @DeleteMapping("/franchises/{franchiseId}/branches/{branchId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deleteFromFranchise(@PathVariable UUID franchiseId, @PathVariable UUID branchId) {
        return deleteBranchUseCase.deleteBranchFromFranchise(franchiseId, branchId);
    }

    /** Obtiene una sucursal por id. {@code 404} si no existe. */
    @GetMapping("/branches/{id}")
    public Mono<BranchResponse> get(@PathVariable UUID id) {
        return getBranchUseCase.getBranch(id)
                .map(branchRestMapper::toResponse);
    }

    /** Cambia el nombre de la sucursal. {@code 404} si no existe. */
    @PutMapping("/branches/{id}")
    public Mono<BranchResponse> update(@PathVariable UUID id,
                                       @Valid @RequestBody BranchRequest request) {
        return updateBranchUseCase.updateBranch(id, branchRestMapper.toDomain(request))
                .map(branchRestMapper::toResponse);
    }

    /** Elimina una sucursal por id. Responde {@code 204}; {@code 404} si no existe; {@code 409} si tiene productos. */
    @DeleteMapping("/branches/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> delete(@PathVariable UUID id) {
        return deleteBranchUseCase.deleteBranch(id);
    }
}
