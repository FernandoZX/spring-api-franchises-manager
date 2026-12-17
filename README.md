# Franchise Manager

API REST para administrar **franquicias**, sus **sucursales** y los **productos** de cada sucursal.
Una franquicia tiene un nombre y sucursales; una sucursal tiene un nombre y productos; un producto tiene un nombre y una cantidad de stock.

## Estado del proyecto

| Alcance | Estado |
|---|---|
| API REST reactiva con Spring Boot (franquicias, sucursales y productos), validaciones, reglas de nombres, paginación y manejo de errores | Implementado y probado (tests unitarios, de controlador y de integración con Testcontainers) |
| Consistencia: actualizaciones atómicas y contadores de hijos en el padre, con transacciones de MongoDB (ver [Consistencia de los datos](#consistencia-de-los-datos)) | Implementado y probado; requiere que MongoDB corra como replica set |
| Persistencia en MongoDB, en local con Docker (replica set `rs0`) y en **MongoDB Atlas** (clúster gratuito M0) | Implementado y probado; la aplicación se ejecutó contra un clúster real de Atlas |
| Empaquetado con Docker (`Dockerfile` y `docker-compose.yaml`, con Mongo local o con Atlas) | Implementado y probado |
| Sondas de salud (`/actuator/health/liveness` y `/actuator/health/readiness`) y `HEALTHCHECK` de la imagen | Implementado; comprobado con la aplicación en Docker (`docker compose ps` muestra `franchise-app` como `healthy`), sin test automatizado |
| CI con GitHub Actions y cobertura con JaCoCo (ver [Tests, CI y cobertura](#tests-ci-y-cobertura)) | El workflow compila, comprueba el formato y ejecuta los tests en cada push a `main` y en cada pull request. La cobertura se genera con los tests, sin umbral mínimo ni publicación |
| Producto con más stock por sucursal (criterio 7) | Implementado (ver [abajo](#producto-con-más-stock-por-sucursal)); con tests del servicio y del repositorio, y comprobado con la aplicación en Docker |
| Terraform que aprovisiona Atlas (`terraform/`) | Escrito y validado (`terraform validate`, `terraform fmt` y `terraform plan` sin conexión). **No se ejecutó `terraform apply`** |

El Terraform de Atlas está preparado, pero no se ejecutó contra un proveedor real, y la aplicación no se desplegó en la nube: el proyecto no tiene presupuesto para costear ese servicio. Para reproducir todo lo demás basta con Docker (ver [Ejecutar la aplicación](#ejecutar-la-aplicación)); no hace falta ninguna cuenta en la nube.

## Tecnologías y dependencias

Tomadas de `build.gradle.kts`:

| Tecnología | Versión | Uso |
|---|---|---|
| Java | 21 (toolchain de Gradle) | Lenguaje |
| Spring Boot | 4.2.0 | Framework |
| Gradle (wrapper) | 9.9.4 | Build |
| `spring-boot-starter-webflux` | gestionada por Spring Boot | API REST reactiva |
| `spring-boot-starter-data-mongodb-reactive` | gestionada por Spring Boot | Acceso reactivo a MongoDB |
| `spring-boot-starter-data-mongodb` | gestionada por Spring Boot | `MongoTemplate` y driver síncrono, que usa Flamingock para las migraciones |
| `spring-boot-starter-validation` | gestionada por Spring Boot | Validación de las peticiones |
| `spring-boot-starter-actuator` | gestionada por Spring Boot | Actuator |
| `springdoc-openapi-starter-webflux-ui` | 3.2.1 | Documentación Swagger UI |
| Flamingock (plugin `io.flamingock`) | 1.1.0 | Migraciones de la base de datos |
| JaCoCo (plugin `jacoco`) | gestionada por Gradle | Informe de cobertura de los tests |
| Spotless (plugin `com.diffplug.spotless`) | 8.12.0 | Formato: imports sin uso, espacios finales y salto de línea final |
| Lombok | gestionada por Spring Boot | Reducción de código repetitivo |
| `spring-boot-devtools` | gestionada por Spring Boot | Solo desarrollo (`developmentOnly`) |
| Testcontainers (`mongodb`, `junit-jupiter`, `spring-boot-testcontainers`) | gestionadas por Spring Boot | Tests de integración con un MongoDB real |
| MongoDB | 9.0 (imagen `mongo:9.0` de `docker-compose.yaml`) | Base de datos |

La aplicación es reactiva, pero lleva también el driver síncrono de MongoDB porque Flamingock aplica las migraciones con un `MongoTemplate` bloqueante. Por qué se mantiene Flamingock en lugar de crear los índices con `ReactiveMongoTemplate` al arrancar está explicado en [ADR 0001](docs/adr/0001-flamingock-para-las-migraciones.md).

## Requisitos

- JDK 21
- Docker: para MongoDB local, para ejecutar la aplicación en contenedor y para los tests (Testcontainers). Con Atlas y `bootRun` solo lo necesitas para los tests

## Ejecutar la aplicación

La aplicación se conecta a la base que indique `MONGODB_URI`, así que puedes usar **MongoDB local** (en Docker) o **MongoDB Atlas** sin tocar el código.

### 1. Variables de entorno

Copia `.env.example` como `.env` y cambia los valores:

```bash
cp .env.example .env
```

| Variable | Descripción |
|---|---|
| `MONGODB_URI` | URI de conexión, con usuario y clave dentro. Decide si la aplicación usa la base local o Atlas |
| `MONGODB_DATABASE` | Nombre de la base de datos (por defecto `franchise_manager`) |
| `MONGODB_USERNAME` y `MONGODB_PASSWORD` | Solo para MongoDB local: usuario root que crea el contenedor. Deben coincidir con los de `MONGODB_URI` |
| `SEED_ENABLED` | `true` carga franquicias, sucursales y productos de prueba al arrancar (por defecto `false`) |

Si la clave tiene caracteres especiales, codifícalos (URL encoding) dentro de la URI.
`.env` está en `.gitignore`: no se sube al repositorio.

### 2. Elegir la base de datos

#### Opción A: MongoDB local

Levanta MongoDB con Docker:

```bash
docker compose up -d
```

Publica el puerto `27017` solo en `127.0.0.1`, guarda los datos en el volumen `mongo-data` y define un healthcheck. MongoDB corre como **replica set de un solo nodo (`rs0`)**, con un `keyFile` porque tiene autenticación: la aplicación necesita transacciones y MongoDB solo las admite en un replica set (ver [Consistencia de los datos](#consistencia-de-los-datos)). El healthcheck inicia el replica set en el primer arranque, así que el contenedor tarda unos segundos en quedar `healthy`.

Deja en `.env` la `MONGODB_URI` local, que lleva `directConnection=true`:

```
MONGODB_URI=mongodb://usuario:clave@localhost:27017/?authSource=admin&directConnection=true
```

El replica set se anuncia con el nombre `franchise-mongo-db`, que solo existe dentro de la red de Compose. `directConnection=true` hace que el driver use el `localhost:27017` indicado y no intente descubrir los miembros del replica set. El driver de Java ya conecta así por defecto cuando la URI tiene un solo host, pero el parámetro lo deja explícito: con `directConnection=false`, desde tu máquina (`./gradlew bootRun`) la conexión agota el tiempo de espera porque no resuelve `franchise-mongo-db`. Con la aplicación dentro de Compose no hace falta: ya usa el host `franchise-mongo-db`.

#### Opción B: MongoDB Atlas

No hace falta `docker compose up -d`: no hay Mongo local. Prepara Atlas una sola vez:

> También puedes crear todo esto con Terraform en lugar de hacerlo a mano: ver [Aprovisionar MongoDB Atlas con Terraform](#aprovisionar-mongodb-atlas-con-terraform).


1. **Crea un clúster.** El plan gratuito (M0) sirve.
2. **Crea un usuario de base de datos** (*Database Access*). Dale permisos sobre tu base (`franchise_manager`): `readWrite` y `dbAdmin`. Al migrar, la aplicación crea colecciones e índices y cambia validadores.
3. **Permite tu IP** (*Network Access*): la desde la que corre la aplicación. `0.0.0.0/0` deja entrar a cualquier IP y solo conviene como paso temporal.
4. **Copia la cadena de conexión** (*Connect → Drivers*), que empieza con `mongodb+srv://`.

Pégala en `.env`, sustituyendo usuario y clave (sin los signos `< >`):

```
MONGODB_URI=mongodb+srv://USUARIO:CLAVE@TU-CLUSTER.xxxxx.mongodb.net/?retryWrites=true&w=majority
MONGODB_DATABASE=franchise_manager
```

- No añadas `authSource=admin`: con `mongodb+srv` Atlas ya lo usa por defecto.
- No pongas el nombre de la base en la URI: sale de `MONGODB_DATABASE`.
- Al arrancar, Flamingock crea `franchises`, `branches` y `products`, además de sus propias colecciones `flamingockAuditLog` y `flamingockLock`.

Errores frecuentes:

| Error | Causa probable |
|---|---|
| `bad auth : authentication failed` | La clave o el usuario del `.env` no coinciden con los de Atlas, o la clave tiene caracteres especiales sin codificar |
| Tiempo de espera agotado al conectar | Tu IP no está permitida en *Network Access* |

### 3. Arrancar la aplicación

Desde la raíz del proyecto, para que lea el `.env`:

```bash
./gradlew bootRun        # Linux / macOS
gradlew.bat bootRun      # Windows
```

Al arrancar, Flamingock aplica las migraciones del paquete `changes` (colecciones, validadores, índices, contadores y recorte de nombres). En la primera ejecución sobre una base vacía el log muestra `applied=8`; sobre una base que ya tenía las 7 primeras, `applied=1 skipped=7`.

### 4. Probar la API

La raíz (`/`) redirige a Swagger UI (`/swagger-ui.html`).

### Ejecutar la aplicación con Docker

El `Dockerfile` construye la aplicación (build multi-etapa con `eclipse-temurin:21`) y `docker-compose.yaml` define dos servicios que la ejecutan, según la base que quieras usar. Con el `.env` del paso 1:

| Base de datos | Comando | Qué levanta |
|---|---|---|
| MongoDB local | `docker compose --profile app up -d --build` | MongoDB y la aplicación |
| MongoDB Atlas | `docker compose --profile atlas up -d --build franchise-app-atlas` | Solo la aplicación, con la `MONGODB_URI` del `.env` |

- En el caso de Atlas hay que nombrar el servicio (`franchise-app-atlas`); si no, Compose también arrancaría el Mongo local.
- Con la base local, dentro de la red de Compose la aplicación usa el host `franchise-mongo-db` en lugar de `localhost`, y toma el usuario y la clave de `MONGODB_USERNAME` y `MONGODB_PASSWORD`.
- Los dos servicios publican el puerto `8080`, así que no pueden estar encendidos a la vez. La aplicación queda en `http://localhost:8080` (Swagger UI en `/swagger-ui.html`).
- La imagen declara un `HEALTHCHECK` que consulta `/actuator/health/readiness` cada 10 segundos, con 30 segundos de margen al arrancar (cubre las migraciones). `docker compose ps` muestra `franchise-app` como `healthy` cuando responde `200`; con el Mongo local, `franchise-mongo` también debe estar `healthy`.

Para detenerlos: `docker compose --profile app down` o `docker compose --profile atlas down`. Con `-v` también se borra el volumen `mongo-data`, es decir, los datos del Mongo local. Lleva siempre el `--profile`: sin él, `down` no toca los servicios de ese perfil y `franchise-app` sigue encendido.

### Despliegue en la nube o en Kubernetes

La aplicación incluye Spring Boot Actuator y expone en el mismo puerto (`8080`) dos endpoints de salud pensados para las sondas de la plataforma:

| Sonda | Ruta | Para qué sirve |
|---|---|---|
| Liveness | `/actuator/health/liveness` | Indica si el proceso está vivo; si falla, la plataforma reinicia el contenedor |
| Readiness | `/actuator/health/readiness` | Indica si la aplicación puede recibir tráfico; si falla, la plataforma deja de enviárselo sin reiniciarla |

Al desplegar en la nube o en Kubernetes, apunta la **readiness probe a `/actuator/health/readiness`** y la **liveness probe a `/actuator/health/liveness`**. Cada una responde `200` con `{"status":"UP"}` cuando está bien. No uses `/actuator/health` para ninguna de las dos: es el estado global y también incluye las dependencias, así que una caída de MongoDB haría que la plataforma reiniciara la aplicación sin necesidad.

Ejemplo para un `Deployment` de Kubernetes:

```yaml
livenessProbe:
  httpGet:
    path: /actuator/health/liveness
    port: 8080
readinessProbe:
  httpGet:
    path: /actuator/health/readiness
    port: 8080
```

Para comprobarlo en local con la aplicación en marcha:

```bash
curl http://localhost:8080/actuator/health/liveness
curl http://localhost:8080/actuator/health/readiness
```

El `HEALTHCHECK` de la imagen lo usan Docker y Docker Compose; Kubernetes lo ignora y se guía solo por las sondas de arriba.

Recuerda que la aplicación no se desplegó en la nube (ver [Estado del proyecto](#estado-del-proyecto)): esta sección documenta cómo configurar las sondas, no un despliegue existente.

### Aprovisionar MongoDB Atlas con Terraform

La carpeta `terraform/` crea en Atlas la persistencia como código, en lugar de hacerlo a mano en la web:

| Recurso | Qué crea |
|---|---|
| `mongodbatlas_project` | Un proyecto de Atlas nuevo |
| `mongodbatlas_advanced_cluster` | Un clúster gratuito (M0) en el proveedor y la región que elijas |
| `mongodbatlas_database_user` | El usuario de la aplicación, con `readWrite` y `dbAdmin` sobre `franchise_manager` y una clave que defines tú (`db_password`) o, si no, una generada de 24 caracteres solo con letras y números |
| `mongodbatlas_project_ip_access_list` | Las IPs que pueden conectarse (*Network Access*) |

Terraform no crea las colecciones ni los índices: de eso se encargan las migraciones de Flamingock cuando arranca la aplicación.

**Requisitos:** Terraform 1.5 o superior (o la imagen `hashicorp/terraform`), el `org_id` de tu organización de Atlas y una API key de esa organización (*Organization Access Manager → API Keys*) con permiso para crear proyectos. Si Atlas exige lista de acceso para las API keys, añade la IP desde la que ejecutas Terraform.

```bash
cd terraform

# Credenciales de la API de Atlas: variables de entorno, nunca en un archivo
export MONGODB_ATLAS_PUBLIC_KEY="..."
export MONGODB_ATLAS_PRIVATE_KEY="..."

cp terraform.tfvars.example terraform.tfvars   # edita org_id y allowed_cidrs

terraform init
terraform plan
terraform apply
```

En PowerShell las variables se definen con `$env:MONGODB_ATLAS_PUBLIC_KEY = "..."`.

Al terminar, lee la URI (es sensible, por eso no se muestra al aplicar) y pégala en tu `.env`:

```bash
terraform output -raw mongodb_uri      # valor para MONGODB_URI
terraform output -raw database_name    # valor para MONGODB_DATABASE
```

Después, arranca la aplicación como en la opción B de arriba.

| Variable | Descripción | Por defecto |
|---|---|---|
| `org_id` | Id de la organización de Atlas | obligatoria |
| `allowed_cidrs` | CIDRs con permiso para conectarse (`0.0.0.0/0` deja entrar a cualquier IP: solo como paso temporal) | obligatoria |
| `project_name` | Nombre del proyecto de Atlas | `spring-franchise-manager-app` |
| `cluster_name` | Nombre del clúster | `franchise-manager` |
| `cloud_provider` y `region_name` | Proveedor (`AWS`, `GCP` o `AZURE`) y región del clúster | `GCP` y `CENTRAL_US` |
| `database_name` y `db_username` | Base de datos y usuario de la aplicación | `franchise_manager` y `franchise_app` |
| `db_password` | Clave del usuario de base de datos (mínimo 8 caracteres; sensible) | se genera |

Ten en cuenta:

- Terraform crea un proyecto y un clúster **nuevos**; no toca los que hayas creado a mano en Atlas.
- `terraform.tfvars` se carga solo y **gana** sobre los valores por defecto. Para cambiar de proveedor (por ejemplo, de AWS a GCP) edita `cloud_provider` y `region_name` ahí, y que la región sea del mismo proveedor. Si el clúster ya existe, cambiar la región lo vuelve a crear y pierde sus datos.
- El estado local (`terraform.tfstate`) contiene la clave del usuario en texto plano. Está en `.gitignore`: no lo subas al repositorio.
- `terraform destroy` borra el proyecto, el clúster y todos sus datos.

### Datos de prueba

Con `SEED_ENABLED=true` se cargan al arrancar, en este orden: 15 franquicias, 2 sucursales por franquicia (`Sucursal Centro` y `Sucursal Norte`, 30 en total) y 3 productos por sucursal (90 en total, con stock distinto dentro de cada sucursal). Es idempotente: lo que ya existe se omite, así que se puede dejar activado en cada arranque.

## Endpoints

Todas las rutas cuelgan de `/api/v1`.

### Franquicias

| Método | Ruta | Descripción |
|---|---|---|
| `POST` | `/franchises` | Crear franquicia |
| `GET` | `/franchises` | Listar franquicias (paginado) |
| `GET` | `/franchises/{id}` | Obtener una franquicia |
| `PUT` | `/franchises/{id}` | Actualizar el nombre |
| `DELETE` | `/franchises/{id}` | Eliminar franquicia |

### Sucursales

| Método | Ruta | Descripción |
|---|---|---|
| `POST` | `/franchises/{franchiseId}/branches` | Agregar sucursal a una franquicia |
| `GET` | `/franchises/{franchiseId}/branches` | Listar las sucursales de una franquicia (paginado) |
| `GET` | `/branches/{id}` | Obtener una sucursal |
| `PUT` | `/branches/{id}` | Actualizar el nombre |
| `DELETE` | `/branches/{id}` | Eliminar sucursal |

### Productos

| Método | Ruta | Descripción |
|---|---|---|
| `POST` | `/branches/{branchId}/products` | Agregar producto a una sucursal |
| `GET` | `/branches/{branchId}/products` | Listar los productos de una sucursal (paginado) |
| `GET` | `/products/{id}` | Obtener un producto |
| `PUT` | `/products/{id}/name` | Actualizar solo el nombre (el stock se conserva) |
| `PUT` | `/products/{id}/stock` | Actualizar solo el stock (el nombre se conserva) |
| `DELETE` | `/products/{id}` | Eliminar producto |

### Producto con más stock por sucursal

| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/franchises/{franchiseId}/products/top-stock` | Por cada sucursal de la franquicia, su producto con más stock |

La respuesta es un arreglo plano, con un elemento por sucursal:

```json
[
  {
    "branchId": "…",
    "branchName": "Sucursal Centro",
    "productId": "…",
    "productName": "Hamburguesa Clásica",
    "stock": 90
  },
  {
    "branchId": "…",
    "branchName": "Sucursal Norte",
    "productId": "…",
    "productName": "Papas Fritas",
    "stock": 62
  }
]
```

- Los elementos van ordenados por el nombre de la sucursal. No está paginado.
- **Comparación de nombres:** el orden de las sucursales y el desempate comparan los nombres por código de carácter, sin ignorar mayúsculas: `Zeta` va antes que `alfa`. Es distinto de la unicidad de nombres, que sí las ignora (ver [Reglas de nombres](#reglas-de-nombres)).
- **Empate:** si dos productos de una sucursal tienen el mismo stock, gana el primero por nombre, con esa misma comparación. Si todos los productos de una sucursal tienen stock `0`, la sucursal aparece con el primero por nombre.
- **Sucursal vacía:** una sucursal sin productos no aparece en la respuesta. Si ninguna sucursal tiene productos, o la franquicia no tiene sucursales, devuelve `[]` con estado `200`.
- Devuelve `404` si la franquicia no existe y `400` si `franchiseId` no es un UUID.
- La ruta `/franchises/products/max-stock` (y el formato anidado `{"franchises": [...]}` que devolvía) ya no existe: este endpoint la sustituye.

### Cuerpos de las peticiones

```json
// POST/PUT franquicia y sucursal
{ "name": "Burger Planet" }

// POST producto
{ "name": "Burger", "stock": 5 }

// PUT /products/{id}/name
{ "name": "Burger XL" }

// PUT /products/{id}/stock
{ "stock": 42 }
```

### Paginación

Los listados marcados como "paginado" (franquicias, sucursales por franquicia y productos por sucursal) aceptan estos parámetros de consulta:

| Parámetro | Descripción | Valor por defecto | Valores válidos |
|---|---|---|---|
| `page` | Número de página, **empezando en 0** | `0` | 0 o mayor |
| `size` | Elementos por página | `20` | de 1 a 100 |

- Los resultados se ordenan por `name`.
- La respuesta es un arreglo JSON con los elementos de esa página; una página sin datos devuelve `[]` con estado `200`.
- Un `page` o `size` fuera de rango, o que no sea un número, devuelve `400`.
- Si la franquicia o la sucursal del listado no existe, devuelve `404`.

Ejemplo: la segunda página de 5 franquicias.

```
GET /api/v1/franchises?page=1&size=5
```

### Reglas y códigos de respuesta

- `stock` es obligatorio, entero y no puede ser negativo.
- Los identificadores son UUID.
- Crear y listar cuelgan del padre (`/franchises/{franchiseId}/branches`, `/branches/{branchId}/products`); leer, actualizar y eliminar operan sobre el recurso por su id (`/branches/{id}`, `/products/{id}`). Hay una sola ruta de borrado por recurso: como los ids son únicos, no hace falta repetir el padre en la ruta.
- Crear devuelve `201`; eliminar devuelve `204`.
- `404` si la franquicia, la sucursal o el producto no existen.
- `400` si la petición no es válida, incluidos los parámetros de paginación fuera de rango.
- `409` si el nombre ya existe (ver [Reglas de nombres](#reglas-de-nombres)).
- `409` al eliminar una franquicia o sucursal que todavía tiene elementos dependientes.
- Los errores se devuelven en formato `ProblemDetail`.

#### Reglas de nombres

Valen para el `name` de franquicias, sucursales y productos, tanto al crear como al renombrar:

- **Obligatorio y no vacío:** un `name` ausente, vacío o solo con espacios devuelve `400`.
- **Máximo 100 caracteres:** más de 100 devuelve `400`. Se cuenta tal como llega en la petición, antes de recortar los espacios.
- **Se recortan los espacios** del principio y del final, tanto al crear como al renombrar (`PUT`): `"  Burger  "` se guarda como `"Burger"`. Se recortan antes de comprobar la unicidad, así que `"  burger  "` choca con `"Burger"` (`409`) también al renombrar. Las respuestas devuelven el nombre tal como está guardado.
- **Únicos sin distinguir mayúsculas:** `"burger"` y `"BURGER"` son el mismo nombre y el segundo devuelve `409`. Los acentos sí distinguen: `"Café"` y `"Cafe"` son nombres distintos.
- **El ámbito de la unicidad depende del recurso:** el nombre de una franquicia es único en todo el sistema; el de una sucursal, solo dentro de su franquicia (dos franquicias pueden tener una `Sucursal Centro`); el de un producto, solo dentro de su sucursal.

La unicidad la garantiza MongoDB con índices únicos con *collation* (idioma `es`, fuerza secundaria: ignora mayúsculas y distingue acentos), creados por la migración `_0007`, y no una consulta previa: dos peticiones simultáneas con el mismo nombre no pueden crear duplicados.

**Nombres guardados con espacios antes de esta regla.** Mientras el renombrado (`PUT`) no recortaba, un nombre como `"  Burger  "` podía guardarse tal cual y esquivar el índice único. La migración `_0008` recorta los que ya estaban así. Si el nombre recortado coincide (ignorando mayúsculas) con otro del mismo ámbito, ese documento se deja como está: la migración no inventa nombres ni impide arrancar. En ese caso escribe un aviso `[trim-names]` en el log con el `_id` del documento, para renombrarlo por la API (que ya recorta y responde `409` si el nombre está tomado).

## Consistencia de los datos

Franquicias, sucursales y productos viven en colecciones separadas, así que las reglas que cruzan colecciones (no borrar un padre con hijos, no crear un hijo sin padre) no las puede garantizar un solo documento. Se resuelven con operaciones atómicas, contadores en el padre y transacciones:

- **Actualizaciones atómicas.** Renombrar y cambiar el stock se hacen con un único `findAndModify` con `$set` sobre ese campo, sin leer el documento para reescribirlo entero. Así, dos peticiones simultáneas sobre campos distintos del mismo producto (un cambio de nombre y uno de stock) no se pisan.
- **Contadores en el padre.** Cada franquicia guarda `branchCount` y cada sucursal `productCount`. Crear un hijo incrementa el contador del padre con `$inc` (si el padre no existe, devuelve `404`) y borrarlo lo decrementa. Eliminar un padre comprueba en la misma operación que su contador sea `0` (`findAndRemove` con esa condición); si no lo es, devuelve `409`. Así no hace falta consultar la otra colección para saber si tiene hijos. La migración `_0006` calculó los contadores de los datos que ya existían.
- **Transacciones.** Crear un hijo (incrementar el contador e insertar) y borrarlo (borrar y decrementar) se ejecutan en una transacción de MongoDB, para que el contador y los hijos no queden desincronizados si una de las dos escrituras falla. Los errores transitorios de la transacción (`TransientTransactionError`) se reintentan hasta 5 veces.
- **Por qué hace falta un replica set.** Las transacciones de varios documentos solo existen en un replica set (o en un clúster con shards): un `mongod` suelto las rechaza y crear o borrar sucursales y productos fallaría. Atlas siempre es un replica set, también el M0; en local, `docker-compose.yaml` arranca MongoDB como replica set de un solo nodo (`rs0`), y los tests de integración hacen lo mismo con `withReplicaSet()` de Testcontainers. Por eso `MONGODB_URI` no puede apuntar a un MongoDB independiente (sin replica set).

## Estructura del proyecto

Arquitectura hexagonal bajo `com.fernandozx.franchisemanager`:

```
domain/            Modelos y excepciones de dominio
application/       Casos de uso (port/in), puertos de salida (port/out) y servicios
infrastructure/
  adapter/in/rest  Controladores, DTOs, mappers y manejo global de errores
  adapter/out/     Adaptadores de persistencia con MongoDB
  config/          Configuración de Spring y de Flamingock
changes/           Migraciones de Flamingock
seed/              Carga de datos de prueba
terraform/         Infraestructura como código: MongoDB Atlas (proyecto, clúster, usuario e IPs)
docs/adr/          Decisiones de arquitectura (por qué Flamingock para las migraciones)
.github/workflows/ CI con GitHub Actions
```

Colecciones de MongoDB: `franchises` (con `branchCount`), `branches` (con `franchiseId` y `productCount`) y `products` (con `branchId`).

## Tests, CI y cobertura

```bash
./gradlew test        # Linux / macOS
gradlew.bat test      # Windows
```

Los tests de integración levantan un MongoDB real con Testcontainers (`mongo:9.0`, como replica set porque la aplicación usa transacciones), por lo que **Docker debe estar en ejecución**. No usan tu MongoDB local ni Atlas: cada ejecución crea y destruye su propia base.

**Cobertura.** Al terminar `test`, JaCoCo genera el informe HTML en `build/reports/jacoco/test/html/index.html`. No hay un umbral mínimo que haga fallar el build ni se publica el informe en ningún sitio: se consulta en local.

**Formato.** Spotless quita los imports sin uso y los espacios al final de línea, y asegura el salto de línea final; no reformatea el estilo. `./gradlew spotlessCheck` comprueba y `./gradlew spotlessApply` corrige.

**CI.** El workflow `.github/workflows/build.yml` ejecuta `./gradlew build` (compilación, `spotlessCheck` y los tests, con Testcontainers) con JDK 21 (Temurin) en `ubuntu-latest`, en cada push a `main` y en cada pull request.
