package com.fernandozx.franchisemanager.infraestructure.config;

import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.application.service.FranchiseService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FranchiseConfig {

    @Bean
    FranchiseService franchiseService(FranchiseRepositoryPort franchiseRepositoryPort) {
        return new FranchiseService(franchiseRepositoryPort);
    }
}
