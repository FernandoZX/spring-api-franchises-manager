package com.fernandozx.franchisemanager;

import org.springframework.boot.SpringApplication;

public class TestFranchiseManagerApplication {

    public static void main(String[] args) {
        SpringApplication.from(FranchiseManagerApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
