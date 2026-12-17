package com.fernandozx.franchisemanager.changes;

import com.fernandozx.franchisemanager.infrastructure.config.TargetSystems;
import com.mongodb.ErrorCategory;
import com.mongodb.MongoWriteException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import io.flamingock.api.annotations.Apply;
import io.flamingock.api.annotations.Change;
import io.flamingock.api.annotations.Rollback;
import io.flamingock.api.annotations.TargetSystem;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Recorta los espacios del principio y del final de los nombres que ya estaban guardados con ellos.
 * Hasta que los controladores empezaron a recortar al renombrar, un {@code PUT} guardaba el nombre tal
 * como llegaba, y {@code "  Burger  "} escapaba del índice único que ignora mayúsculas (_0007) frente a
 * {@code "Burger"}.
 *
 * <p>Un nombre recortado puede coincidir, ignorando mayúsculas, con otro del mismo ámbito (la franquicia
 * para las sucursales, la sucursal para los productos, todo el sistema para las franquicias). La migración
 * no inventa nombres ni borra datos: esos documentos se dejan como están y se avisa en el log con su
 * {@code _id}, para que se renombren por la API. Tampoco impide arrancar la aplicación.
 *
 * <p>Los documentos se recorren por {@code _id}, de modo que, si dos nombres distintos solo se diferencian
 * en los espacios, siempre se recorta el mismo. No es transaccional y es idempotente: repetirla no cambia
 * nada. Compara con {@link String#strip()}, igual que los controladores.
 */
@TargetSystem(id = TargetSystems.MONGODB_TARGET_SYSTEM)
@Change(id = "trim-names", author = "fernandozx", transactional = false)
public class _0008__TrimNames {

    private static final Logger log = LoggerFactory.getLogger(_0008__TrimNames.class);

    /** Recorta los nombres de franquicias, sucursales y productos. */
    @Apply
    public void apply(MongoTemplate mongoTemplate) {
        trim(mongoTemplate.getCollection("franchises"), null);
        trim(mongoTemplate.getCollection("branches"), "franchiseId");
        trim(mongoTemplate.getCollection("products"), "branchId");
    }

    /**
     * No hay marcha atrás: el recorte descarta los espacios y no se guardan. Se declara vacía para que
     * Flamingock pueda tratar un fallo a medias; repetir {@link #apply} termina el trabajo.
     */
    @Rollback
    public void rollback(MongoTemplate mongoTemplate) {
        // Intencionadamente vacío: los espacios recortados no se pueden recuperar.
    }

    /**
     * @param scopeField campo del padre dentro del cual el nombre es único, o {@code null} si lo es en
     *                   toda la colección
     */
    private void trim(MongoCollection<Document> collection, String scopeField) {
        String collectionName = collection.getNamespace().getCollectionName();
        List<Document> candidates = findNamesWithSurroundingSpaces(collection, scopeField);
        long trimmed = 0;
        long untouched = 0;

        for (Document document : candidates) {
            String original = document.getString("name");
            String clean = original.strip();
            Object id = document.get("_id");

            if (clean.isEmpty()) {
                log.warn("[trim-names] {}: {} is left as it was: its name is only spaces", collectionName, id);
                untouched++;
            } else if (rename(collection, id, original, clean)) {
                trimmed++;
            } else {
                untouched++;
            }
        }
        log.info("[trim-names] {}: {} trimmed, {} left as they were", collectionName, trimmed, untouched);
    }

    /** Los documentos cuyo nombre cambia al recortarlo, por {@code _id}. Solo trae los campos que hacen falta. */
    private List<Document> findNamesWithSurroundingSpaces(MongoCollection<Document> collection, String scopeField) {
        Bson projection = scopeField == null
                ? Projections.include("name")
                : Projections.include("name", scopeField);
        List<Document> candidates = new ArrayList<>();
        for (Document document : collection.find().projection(projection).sort(Sorts.ascending("_id"))) {
            if (document.get("name") instanceof String name && !name.equals(name.strip())) {
                candidates.add(document);
            }
        }
        return candidates;
    }

    /**
     * Cambia el nombre solo si sigue siendo el que se leyó, para no pisar un cambio concurrente de la
     * aplicación. La unicidad la decide el índice único de _0007 (el mismo que la aplica en cada alta y
     * renombrado), no una comprobación propia: si el nombre recortado ya lo tiene otro documento del mismo
     * ámbito, el índice rechaza el cambio y el documento se queda como estaba.
     *
     * @return si el documento se modificó
     */
    private boolean rename(MongoCollection<Document> collection, Object id, String original, String clean) {
        try {
            return collection.updateOne(Filters.and(Filters.eq("_id", id), Filters.eq("name", original)),
                    Updates.set("name", clean)).getModifiedCount() == 1;
        } catch (MongoWriteException e) {
            if (e.getError().getCategory() != ErrorCategory.DUPLICATE_KEY) {
                throw e;
            }
            log.warn("[trim-names] {}: {} keeps the name '{}': '{}' is already taken in its scope",
                    collection.getNamespace().getCollectionName(), id, original, clean);
            return false;
        }
    }
}
