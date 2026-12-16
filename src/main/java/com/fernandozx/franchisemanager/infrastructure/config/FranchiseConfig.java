package com.fernandozx.franchisemanager.infrastructure.config;

import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.application.service.FranchiseService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registra {@code FranchiseService} como bean (la capa de aplicación no depende de Spring). */
@Configuration
public class FranchiseConfig {

    @Bean
    FranchiseService franchiseService(FranchiseRepositoryPort franchiseRepositoryPort,
                                      BranchRepositoryPort branchRepositoryPort) {
        return new FranchiseService(franchiseRepositoryPort, branchRepositoryPort);
    }
}
