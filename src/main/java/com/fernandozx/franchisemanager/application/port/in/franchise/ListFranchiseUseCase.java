package com.fernandozx.franchisemanager.application.port.in.franchise;

import com.fernandozx.franchisemanager.domain.model.Franchise;
import reactor.core.publisher.Flux;

/** Caso de uso: listar franquicias. */
public interface ListFranchiseUseCase {

    /** Una página de franquicias ordenadas por nombre. {@code page} empieza en 0. */
    Flux<Franchise> getFranchises(int page, int size);

    /** Todas las franquicias sin paginar. Solo para uso interno (seeders), no exponer por la API. */
    Flux<Franchise> getAllFranchises();
}
