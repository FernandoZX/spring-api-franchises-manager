package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence;

import com.fernandozx.franchisemanager.application.port.out.TransactionRunner;
import com.mongodb.MongoException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;
import reactor.util.retry.RetryBackoffSpec;

import java.time.Duration;
import java.util.function.Supplier;

@Component
@RequiredArgsConstructor
public class MongoTransactionRunner implements TransactionRunner {
    private static final RetryBackoffSpec TRANSIENT_RETRY = Retry.backoff(5, Duration.ofMillis(10))
            .filter(MongoTransactionRunner::isTransient)
            .onRetryExhaustedThrow((spec, signal) -> signal.failure());

    private final TransactionalOperator transactionalOperator;

    @Override
    public <T> Mono<T> inTransaction(Supplier<Mono<T>> work) {
        return Mono.defer(() -> transactionalOperator.transactional(Mono.defer(work)))
                .retryWhen(TRANSIENT_RETRY);
    }

    private static boolean isTransient(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof MongoException mongo
                    && mongo.hasErrorLabel(MongoException.TRANSIENT_TRANSACTION_ERROR_LABEL)) {
                return true;
            }
        }
        return false;
    }

}
