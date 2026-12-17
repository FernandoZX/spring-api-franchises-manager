package com.fernandozx.franchisemanager.infrastructure.config;

import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.ProductRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.TransactionRunner;
import com.fernandozx.franchisemanager.application.service.ProductService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registra {@code ProductService} como bean (la capa de aplicación no depende de Spring). */
@Configuration
public class ProductConfig {

    @Bean
    ProductService productService(ProductRepositoryPort productRepositoryPort,
                                  BranchRepositoryPort branchRepositoryPort,
                                  FranchiseRepositoryPort franchiseRepositoryPort,
                                  TransactionRunner transactionRunner) {
        return new ProductService(productRepositoryPort, branchRepositoryPort, franchiseRepositoryPort,
                transactionRunner);
    }

}
