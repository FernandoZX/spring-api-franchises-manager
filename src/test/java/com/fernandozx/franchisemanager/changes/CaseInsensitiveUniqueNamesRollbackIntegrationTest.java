package com.fernandozx.franchisemanager.changes;

import com.fernandozx.franchisemanager.TestcontainersConfiguration;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ejecuta el {@code @Rollback} de {@link _0007__AddCaseInsensitiveUniqueNames} contra un Mongo real. La base
 * ya tiene los índices porque la aplicación aplicó la migración al arrancar; al terminar se vuelven a crear,
 * para no dejar a las demás pruebas sin la restricción de nombres.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "app.seed.enabled=false")
class CaseInsensitiveUniqueNamesRollbackIntegrationTest {

    private static final String FRANCHISES_INDEX = "name_ci_unique";
    private static final String BRANCHES_INDEX = "franchiseId_name_ci_unique";
    private static final String PRODUCTS_INDEX = "branchId_name_ci_unique";

    @Autowired
    private MongoTemplate mongoTemplate;

    private List<String> indexNames(String collection) {
        List<String> names = new ArrayList<>();
        for (Document index : mongoTemplate.getCollection(collection).listIndexes()) {
            names.add(index.getString("name"));
        }
        return names;
    }

    @Test
    void rollbackDropsTheThreeIndexes_toleratesTheirAbsence_andApplyCreatesThemAgain() {
        _0007__AddCaseInsensitiveUniqueNames migration = new _0007__AddCaseInsensitiveUniqueNames();
        assertThat(indexNames("franchises")).contains(FRANCHISES_INDEX);
        assertThat(indexNames("branches")).contains(BRANCHES_INDEX);
        assertThat(indexNames("products")).contains(PRODUCTS_INDEX);

        try {
            migration.rollback(mongoTemplate);

            assertThat(indexNames("franchises")).doesNotContain(FRANCHISES_INDEX);
            assertThat(indexNames("branches")).doesNotContain(BRANCHES_INDEX);
            assertThat(indexNames("products")).doesNotContain(PRODUCTS_INDEX);

            // Repetirlo, o hacerlo tras un apply a medias, no falla
            migration.rollback(mongoTemplate);
        } finally {
            migration.apply(mongoTemplate);
        }

        assertThat(indexNames("franchises")).contains(FRANCHISES_INDEX);
        assertThat(indexNames("branches")).contains(BRANCHES_INDEX);
        assertThat(indexNames("products")).contains(PRODUCTS_INDEX);
    }
}
