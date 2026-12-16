package com.fernandozx.franchisemanager.infrastructure.config;

import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.ProductRepositoryPort;
import com.fernandozx.franchisemanager.application.service.ProductService;
import com.fernandozx.franchisemanager.application.service.TopStockProductService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ProductConfig {

    @Bean
    ProductService productService(ProductRepositoryPort productRepositoryPort,
                                  BranchRepositoryPort branchRepositoryPort) {
        return new ProductService(productRepositoryPort, branchRepositoryPort);
    }

    @Bean
    TopStockProductService topStockProductService(FranchiseRepositoryPort franchiseRepositoryPort,
                                                  BranchRepositoryPort branchRepositoryPort,
                                                  ProductRepositoryPort productRepositoryPort) {
        return new TopStockProductService(franchiseRepositoryPort, branchRepositoryPort, productRepositoryPort);
    }
}
