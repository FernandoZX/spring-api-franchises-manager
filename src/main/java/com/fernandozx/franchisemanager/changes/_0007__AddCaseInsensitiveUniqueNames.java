package com.fernandozx.franchisemanager.changes;

import com.fernandozx.franchisemanager.infrastructure.config.TargetSystems;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Collation;
import com.mongodb.client.model.CollationStrength;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import io.flamingock.api.annotations.Apply;
import io.flamingock.api.annotations.Change;
import io.flamingock.api.annotations.Rollback;
import io.flamingock.api.annotations.TargetSystem;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;

@TargetSystem(id = TargetSystems.MONGODB_TARGET_SYSTEM)
@Change(id = "add-case-insensitive-unique-names", author = "fernandozx", transactional = false)
public class _0007__AddCaseInsensitiveUniqueNames {

    private static final String FRANCHISES_INDEX = "name_ci_unique";
    private static final String BRANCHES_INDEX = "franchiseId_name_ci_unique";
    private static final String PRODUCTS_INDEX = "branchId_name_ci_unique";

    @Apply
    public void apply(MongoTemplate mongoTemplate) {
        Collation caseInsensitive = Collation.builder().locale("es")
                .collationStrength(CollationStrength.SECONDARY).build();
        mongoTemplate.getCollection("franchises").createIndex(Indexes.ascending("name"),
                new IndexOptions().name(FRANCHISES_INDEX).unique(true).collation(caseInsensitive));
        mongoTemplate.getCollection("branches").createIndex(Indexes.ascending("franchiseId", "name"),
                new IndexOptions().name(BRANCHES_INDEX).unique(true).collation(caseInsensitive));
        mongoTemplate.getCollection("products").createIndex(Indexes.ascending("branchId", "name"),
                new IndexOptions().name(PRODUCTS_INDEX).unique(true).collation(caseInsensitive));
    }

    /** Borra los tres índices. Si falta alguno, porque {@link #apply} se quedó a medias, no falla. */
    @Rollback
    public void rollback(MongoTemplate mongoTemplate) {
        dropIfExists(mongoTemplate.getCollection("franchises"), FRANCHISES_INDEX);
        dropIfExists(mongoTemplate.getCollection("branches"), BRANCHES_INDEX);
        dropIfExists(mongoTemplate.getCollection("products"), PRODUCTS_INDEX);
    }

    private static void dropIfExists(MongoCollection<Document> collection, String indexName) {
        for (Document index : collection.listIndexes()) {
            if (indexName.equals(index.getString("name"))) {
                collection.dropIndex(indexName);
                return;
            }
        }
    }
}
