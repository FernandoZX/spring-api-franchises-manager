package com.fernandozx.franchisemanager.infrastructure.config;

import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.ProductRepositoryPort;
import com.fernandozx.franchisemanager.application.service.BranchService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BranchConfig {

    @Bean
    BranchService branchService(BranchRepositoryPort branchRepositoryPort,
                                FranchiseRepositoryPort franchiseRepositoryPort,
                                ProductRepositoryPort productRepositoryPort) {
        return new BranchService(branchRepositoryPort, franchiseRepositoryPort, productRepositoryPort);
    }
}
