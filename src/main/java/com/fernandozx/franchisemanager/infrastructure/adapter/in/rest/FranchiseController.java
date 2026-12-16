package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest;

import com.fernandozx.franchisemanager.application.port.in.franchise.*;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto.FranchiseRequest;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto.FranchiseResponse;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.mapper.FranchiseRestMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/franchises")
@RequiredArgsConstructor
public class FranchiseController {
    private final CreateFranchiseUseCase createFranchiseUseCase;
    private final UpdateFranchiseUseCase updateFranchiseUseCase;
    private final DeleteFranchiseUseCase deleteFranchiseUseCase;
    private final GetFranchiseUseCase getFranchiseUseCase;
    private final ListFranchiseUseCase listFranchiseUseCase;
    private final FranchiseRestMapper franchiseRestMapper;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<FranchiseResponse> create(@Valid @RequestBody FranchiseRequest request) {
        return createFranchiseUseCase.createFranchise(franchiseRestMapper.toDto(request))
                .map(franchiseRestMapper::toResponse);
    }

    @GetMapping
    public Flux<FranchiseResponse> list(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page cannot be negative") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "size must be at least 1")
            @Max(value = 100, message = "size cannot exceed 100") int size) {
        return listFranchiseUseCase.getFranchises(page, size)
                .map(franchiseRestMapper::toResponse);
    }

    @GetMapping("/{id}")
    public Mono<FranchiseResponse> get(@PathVariable UUID id) {
        return getFranchiseUseCase.getFranchise(id)
                .map(franchiseRestMapper::toResponse);
    }

    @PutMapping("/{id}")
    public Mono<FranchiseResponse> update(@PathVariable UUID id,
                                          @Valid @RequestBody FranchiseRequest request) {
        return updateFranchiseUseCase.updateFranchise(id, franchiseRestMapper.toDto(request))
                .map(franchiseRestMapper::toResponse);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> delete(@PathVariable UUID id) {
        return deleteFranchiseUseCase.deleteFranchise(id);
    }
}
