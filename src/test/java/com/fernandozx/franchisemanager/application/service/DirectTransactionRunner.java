package com.fernandozx.franchisemanager.application.service;

import com.fernandozx.franchisemanager.application.port.out.TransactionRunner;
import reactor.core.publisher.Mono;

import java.util.function.Supplier;

/**
 * {@code TransactionRunner} de pruebas: ejecuta el trabajo tal cual, sin transacción, y cuenta cuántas
 * veces se pidió una. Sirve para comprobar que una operación se ejecutó dentro de una transacción.
 */
class DirectTransactionRunner implements TransactionRunner {

    private int calls;

    @Override
    public <T> Mono<T> inTransaction(Supplier<Mono<T>> work) {
        return Mono.defer(() -> {
            calls++;
            return work.get();
        });
    }

    /** Veces que se abrió una transacción. */
    int calls() {
        return calls;
    }
}
