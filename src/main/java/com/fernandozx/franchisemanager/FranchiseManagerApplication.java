package com.fernandozx.franchisemanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada de Franchise Manager: API REST reactiva para administrar franquicias, sus sucursales
 * y los productos de cada sucursal, con persistencia en MongoDB.
 */
@SpringBootApplication
public class FranchiseManagerApplication {

    /** Arranca la aplicación Spring Boot. */
    public static void main(String[] args) {
        SpringApplication.run(FranchiseManagerApplication.class, args);
    }

}
