package com.fernandozx.franchisemanager.infrastructure.config;

import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.ProductRepositoryPort;
import com.fernandozx.franchisemanager.application.service.BranchService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registra {@code BranchService} como bean. El servicio es una clase de la capa de aplicación sin
 * anotaciones de Spring, así que el cableado se hace aquí, en infraestructura.
 */
@Configuration
public class BranchConfig {

    @Bean
    BranchService branchService(BranchRepositoryPort branchRepositoryPort,
                                FranchiseRepositoryPort franchiseRepositoryPort,
                                ProductRepositoryPort productRepositoryPort) {
        return new BranchService(branchRepositoryPort, franchiseRepositoryPort, productRepositoryPort);
    }
}
