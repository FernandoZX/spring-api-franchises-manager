package com.fernandozx.franchisemanager.infrastructure.adapter.out.mapper;

import java.util.List;
import java.util.function.Function;

/**
 * Contrato genérico de conversión entre un modelo de dominio y su documento de persistencia.
 * Cada implementación solo define la conversión de un elemento; las listas (null-safe) se heredan.
 *
 * @param <M> modelo de dominio
 * @param <D> documento de persistencia
 */
public interface PersistenceMapper<M, D> {

    /** Modelo de dominio a documento de persistencia. */
    D toDocument(M model);

    /** Documento de persistencia a modelo de dominio. */
    M toDomain(D document);

    /** Convierte una lista de modelos; {@code null} se trata como lista vacía. */
    default List<D> toDocuments(List<M> models) {
        return mapList(models, this::toDocument);
    }

    /** Convierte una lista de documentos; {@code null} se trata como lista vacía. */
    default List<M> toDomains(List<D> documents) {
        return mapList(documents, this::toDomain);
    }

    private static <S, T> List<T> mapList(List<S> source, Function<S, T> mapper) {
        return source == null ? List.of() : source.stream().map(mapper).toList();
    }
}
