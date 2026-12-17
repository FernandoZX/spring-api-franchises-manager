# ADR 0001: Mantener Flamingock para las migraciones de MongoDB

- **Estado:** aceptada
- **Fecha:** 2026-12-17
- **Alcance:** `build.gradle.kts`, `infrastructure/config/FlamingockConfig.java` y el paquete `changes/`

## Contexto

La aplicación es reactiva (WebFlux + `spring-boot-starter-data-mongodb-reactive`), pero Flamingock aplica
las migraciones con un `MongoTemplate` **bloqueante**. Por eso el proyecto declara también
`spring-boot-starter-data-mongodb`, que trae el driver síncrono (`mongodb-driver-sync`) junto al reactivo.

El hallazgo que motivó este documento decía que Flamingock obliga a cargar el driver síncrono *solo para
crear 3 colecciones e índices*, y proponía sustituirlo por `ReactiveMongoTemplate.indexOps(...)` ejecutado
al arrancar.

### Qué hacen realmente las migraciones

No son solo colecciones e índices. Hay 8 cambios en `changes/`:

| Cambio | Qué hace | Tipo |
|---|---|---|
| `_0001` `_0002` `_0003` | Crean `franchises`, `branches` y `products` con su validador `$jsonSchema`; `franchises` además con índice único sobre `name` | Esquema |
| `_0004` | Cambia a referencias al padre: nuevos validadores (`collMod`) que exigen `franchiseId` y `branchId`, índices `franchiseId` y `{branchId, name}` único, y **elimina con `$unset` el array `branches` que las franquicias llevaban embebido** | Esquema **y datos** |
| `_0005` | Índice `{branchId, stock desc, name}` | Índice |
| `_0006` | **Calcula una vez** `productCount` y `branchCount` contando los datos ya existentes; después los mantiene la aplicación | **Datos** |
| `_0007` | Índices únicos que ignoran mayúsculas (`collation` `es`, fuerza secundaria) sobre `name`, `{franchiseId, name}` y `{branchId, name}` | Índice |
| `_0008` | **Recorta** los espacios al borde de los nombres que un `PUT` había guardado sin recortar. Si el nombre recortado ya lo tiene otro del mismo ámbito, el índice de `_0007` lo rechaza y el documento se deja como está, con un aviso en el log | **Datos** |

Dicho de otro modo: la mitad de lo que hacen no es "crear un índice si no existe", sino cambiar datos o
cambiar el esquema de una colección que ya tiene documentos.

### Coste medido de mantenerlo

Medido sobre el classpath de ejecución (`./gradlew dependencies --configuration runtimeClasspath`) y los
jars de la caché de Gradle:

| Componente | Tamaño |
|---|---|
| 13 artefactos `io.flamingock` en el classpath de ejecución | ≈ 590 KB (`flamingock-core` 288 KB, `flamingock-core-commons` 152 KB, el resto son módulos pequeños) |
| `mongodb-driver-sync` | 175 KB |
| **Total** | **≈ 0,8 MB** |

`mongodb-driver-core` (2 MB) lo comparten el driver síncrono y el reactivo, así que no cuenta como coste
adicional. El tamaño no es el problema; los costes reales son otros:

- **Dos clientes de MongoDB** en el mismo proceso: el reactivo para la API y el síncrono para las migraciones,
  cada uno con su pool de conexiones y sus hilos de monitorización.
- **Complejidad de build:** el plugin `io.flamingock` más un procesador de anotaciones que genera los
  metadatos de las migraciones. El plugin pasa opciones `-Aflamingock.*` también a los tests, y
  `build.gradle.kts` tiene que quitarlas en `compileTestJava`.
- **Dos colecciones propias** en la base (`flamingockAuditLog`, `flamingockLock`).

Ya se recortó lo que sobraba: `build.gradle.kts` excluye del classpath de ejecución los módulos de Flamingock
para SQL, DynamoDB y Couchbase y los importadores de Mongock que no se usan.

## Opciones consideradas

### A. Mantener Flamingock (elegida)

Sigue como está: migraciones versionadas en `changes/`, con registro de lo aplicado y candado.

### B. `ReactiveMongoTemplate.indexOps(...)` al arrancar

Un `ApplicationRunner` que cree colecciones, validadores e índices con la API reactiva.

**A favor:**
- Se eliminan Flamingock (≈ 590 KB), el driver síncrono (175 KB), el segundo cliente de Mongo y el plugin
  de Gradle con su procesador de anotaciones.
- Un solo modelo de acceso a la base: todo reactivo.

**En contra:**
- *Técnicamente se puede escribir todo con `ReactiveMongoTemplate`* (`createCollection` con validador,
  `executeCommand` para `collMod`, índices con `collation`). Lo que no existe en ese enfoque es el
  **control de versiones**, y habría que reconstruirlo a mano:
  - **Una sola vez y en orden.** `_0006` (el recuento de contadores) y el `$unset` de `_0004` son
    migraciones de datos: no son idempotentes por naturaleza y no deben repetirse en cada arranque. Un
    código de "asegurar el estado" se ejecuta siempre, y tendría que comprobar por su cuenta si ya se hizo.
  - **Cualquier estado de partida.** Con migraciones numeradas, una base en el estado 3 y otra en el 7
    llegan al mismo final. Con un "asegurar" hay que razonar a mano cada combinación posible.
  - **Definiciones en conflicto.** Crear un índice con las mismas claves pero otras opciones falla
    (`IndexOptionsConflict`). Cambiar un índice existente exige borrarlo y recrearlo en el orden correcto,
    algo que una lista versionada expresa de forma natural y un "crear si no existe" no.
  - **Varias instancias.** Flamingock serializa el arranque con un candado (`flamingockLock`). Con
    `indexOps` cada réplica ejecutaría el código a la vez; los índices son idempotentes, pero un recuento
    de contadores que corre mientras otra réplica ya está sirviendo escrituras puede dejar valores
    desfasados.
  - **Rastro y marcha atrás.** Flamingock deja en `flamingockAuditLog` qué se aplicó, cuándo y con qué
    resultado, y los cambios pueden declarar un `@Rollback` (todas, de `_0001` a `_0008`, lo tienen; el de `_0008` tiene el cuerpo vacío porque el recorte no se puede deshacer).
- Sustituirlo implica **escribir y mantener un mini-gestor de migraciones** propio para cubrir lo anterior.
- Las bases existentes ya tienen `flamingockAuditLog` con las migraciones aplicadas registradas; el código nuevo
  tendría que tolerar esa colección y llegar al mismo estado final desde cualquier punto de partida.

### C. `spring.data.mongodb.auto-index-creation` con anotaciones en los documentos

Descartada: solo cubre índices (no validadores ni migraciones de datos) y Spring Data MongoDB lo tiene
desactivado por defecto precisamente porque no se recomienda crear índices de forma automática en producción.

## Decisión

**Se mantiene Flamingock (opción A).** El ahorro de la opción B (≈ 0,8 MB y un segundo cliente) es real
pero pequeño, y a cambio habría que reimplementar justo lo que Flamingock aporta: ejecución única, orden,
registro, candado y marcha atrás. Con cambios de datos como `_0004` y `_0006` en el historial, ese
control de versiones no es un lujo.

## Consecuencias

- Se acepta el segundo cliente de MongoDB (síncrono) y el coste de build del plugin.
- `application` y `domain` **no dependen** de Flamingock ni del driver síncrono: todo vive en `changes/` y
  en `FlamingockConfig`. Las migraciones se ejecutan al arrancar y la aplicación sigue siendo reactiva.
- Los cambios de esquema futuros se hacen como migraciones nuevas (`_0008`, ...), nunca editando las ya
  aplicadas.
- La dependencia `spring-boot-starter-data-mongodb` de `build.gradle.kts` tiene un motivo que ahora está
  documentado: aporta el `MongoTemplate` y el driver síncrono que Flamingock necesita.

## Cuándo volver a valorarlo

Esta decisión depende de cómo es el proyecto hoy. Conviene reabrirla si ocurre alguno de estos casos:

1. **El esquema deja de cambiar.** Si en un tiempo razonable no aparece una migración nueva y la base solo
   necesita sus índices, la opción B (o C) se vuelve mucho más barata.
2. **Las migraciones se reducen a índices.** Si ya no hay migraciones de datos ni de validadores, el
   argumento de "ejecución única" pierde peso.
3. **El coste de build o de runtime molesta de verdad:** el segundo cliente de Mongo, el tiempo de build,
   o un objetivo de imagen nativa (GraalVM, hoy comentado en `build.gradle.kts`).
4. **Flamingock deja de mantenerse** o su versión deja de ser compatible con la de Spring Boot del proyecto.

Si se decide cambiar, el camino seguro es: dejar el código de arranque reactivo equivalente al estado final
de las 8 migraciones, tolerar la colección `flamingockAuditLog` existente (sin leerla ni borrarla), probarlo
contra bases en estados intermedios y solo entonces quitar la dependencia.

## Observación pendiente (no forma parte de esta decisión)

Tras `_0007` las colecciones conservan los índices únicos antiguos, que distinguen mayúsculas, junto a los
nuevos: `name_1` en `franchises` y `branchId_1_name_1` en `products`. El índice único que ignora mayúsculas
ya impone una restricción más estricta, así que los antiguos son redundantes y solo encarecen las
escrituras. Quitarlos sería una migración nueva (`_0009`, porque `_0008` ya recorta nombres), no una edición de `_0001` o `_0004`.
