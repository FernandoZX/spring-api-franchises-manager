package com.fernandozx.franchisemanager.infrastructure.config;

/** Identificadores de los sistemas destino de las migraciones de Flamingock. */
public final class TargetSystems {
    /** Id del sistema MongoDB; las migraciones lo referencian con {@code @TargetSystem}. */
    public static final String MONGODB_TARGET_SYSTEM = "mongodb-franchisemanager";

    private TargetSystems() {
    }
}
