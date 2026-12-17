package com.fernandozx.franchisemanager.application.port.out;

import reactor.core.publisher.Mono;

import java.util.function.Supplier;

/** Ejecuta trabajo reactivo dentro de una transacción, sin que la capa de aplicación dependa de Spring ni de MongoDB. */
public interface TransactionRunner {

    /**
     * Ejecuta {@code work} en una transacción: la confirma si termina bien y la deshace si falla. Los errores
     * transitorios de la transacción se reintentan (hasta 5 veces), así que {@code work} se evalúa en cada
     * intento y no debe tener efectos fuera de ella.
     *
     * @param work el trabajo a ejecutar, que se crea de nuevo en cada intento
     * @return lo que emite {@code work}
     */
    <T> Mono<T> inTransaction(Supplier<Mono<T>> work);
}
