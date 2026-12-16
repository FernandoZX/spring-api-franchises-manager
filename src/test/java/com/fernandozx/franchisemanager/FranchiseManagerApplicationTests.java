package com.fernandozx.franchisemanager;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "app.seed.enabled=false")
class FranchiseManagerApplicationTests {

    @Test
    void contextLoads() {
    }

}
