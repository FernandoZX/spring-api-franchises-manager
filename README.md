# Franchise Manager

API REST para administrar **franquicias**, sus **sucursales** y los **productos** de cada sucursal.
Una franquicia tiene un nombre y sucursales; una sucursal tiene un nombre y productos; un producto tiene un nombre y una cantidad de stock.

## Estado del proyecto

| Alcance | Estado |
|---|---|
| API REST reactiva con Spring Boot (franquicias, sucursales y productos), validaciones, paginación y manejo de errores | Implementado y probado (tests unitarios, de controlador y de integración con Testcontainers) |
| Persistencia en MongoDB, en local con Docker y en **MongoDB Atlas** (clúster gratuito M0) | Implementado y probado; la aplicación se ejecutó contra un clúster real de Atlas |
| Empaquetado con Docker (`Dockerfile` y `docker-compose.yaml`, con Mongo local o con Atlas) | Implementado y probado |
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
| Lombok | gestionada por Spring Boot | Reducción de código repetitivo |
| `spring-boot-devtools` | gestionada por Spring Boot | Solo desarrollo (`developmentOnly`) |
| Testcontainers (`mongodb`, `junit-jupiter`, `spring-boot-testcontainers`) | gestionadas por Spring Boot | Tests de integración con un MongoDB real |
| MongoDB | 9.0 (imagen `mongo:9.0` de `docker-compose.yaml`) | Base de datos |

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

Publica el puerto `27017` solo en `127.0.0.1`, guarda los datos en el volumen `mongo-data` y define un healthcheck. Deja en `.env` la `MONGODB_URI` local del ejemplo:

```
MONGODB_URI=mongodb://usuario:clave@localhost:27017/?authSource=admin
```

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

Al arrancar, Flamingock aplica las migraciones del paquete `changes` (colecciones, validadores e índices). En la primera ejecución sobre una base vacía el log muestra `applied=5`.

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

Para detenerlos: `docker compose --profile app down` o `docker compose --profile atlas down`.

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
| `project_name` y `cluster_name` | Nombres del proyecto y del clúster | `franchise-manager` |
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
| `DELETE` | `/franchises/{franchiseId}/branches/{branchId}` | Eliminar una sucursal de la franquicia |
| `GET` | `/branches/{id}` | Obtener una sucursal |
| `PUT` | `/branches/{id}` | Actualizar el nombre |
| `DELETE` | `/branches/{id}` | Eliminar sucursal |

### Productos

| Método | Ruta | Descripción |
|---|---|---|
| `POST` | `/branches/{branchId}/products` | Agregar producto a una sucursal |
| `GET` | `/branches/{branchId}/products` | Listar los productos de una sucursal (paginado) |
| `DELETE` | `/branches/{branchId}/products/{productId}` | Eliminar un producto de la sucursal |
| `GET` | `/products/{id}` | Obtener un producto |
| `PUT` | `/products/{id}/name` | Actualizar solo el nombre (el stock se conserva) |
| `PUT` | `/products/{id}/stock` | Actualizar solo el stock (el nombre se conserva) |
| `DELETE` | `/products/{id}` | Eliminar producto |

### Productos por sucursal, de mayor a menor stock

| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/franchises/{franchiseId}/products/top-stock` | Una franquicia puntual: todas sus sucursales, cada una con todos sus productos de mayor a menor stock |
| `GET` | `/franchises/products/max-stock` | Sin id: una página de franquicias, con todas sus sucursales y los productos de cada una de mayor a menor stock (paginado) |

Las dos devuelven el mismo formato. Con `top-stock`, `franchises` trae un único elemento:

```json
{
  "franchises": [
    {
      "id": "…",
      "name": "Burger Planet",
      "branches": [
        {
          "id": "…",
          "name": "Sucursal Centro",
          "products": [
            { "id": "…", "name": "Hamburguesa Clásica", "stock": 90 },
            { "id": "…", "name": "Papas Fritas", "stock": 62 }
          ]
        }
      ]
    }
  ]
}
```

- En cada sucursal, `products` trae **todos** sus productos, del que tiene más stock al que tiene menos; si dos empatan, por nombre.
- Las sucursales y las franquicias se ordenan por nombre. Una sucursal sin productos aparece con `products: []`, y una franquicia sin sucursales con `branches: []`.
- `top-stock` devuelve `404` si la franquicia no existe.
- `max-stock` acepta `page` y `size` (ver Paginación).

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

Los listados marcados como "paginado" (franquicias, sucursales por franquicia, productos por sucursal y `max-stock`) aceptan estos parámetros de consulta:

| Parámetro | Descripción | Valor por defecto | Valores válidos |
|---|---|---|---|
| `page` | Número de página, **empezando en 0** | `0` | 0 o mayor |
| `size` | Elementos por página | `20` | de 1 a 100 |

- Los resultados se ordenan por `name`.
- La respuesta es un arreglo JSON con los elementos de esa página; una página sin datos devuelve `[]` con estado `200`. En `max-stock` la lista va dentro de `franchises` (`{"franchises": []}`).
- Un `page` o `size` fuera de rango, o que no sea un número, devuelve `400`.
- Si la franquicia o la sucursal del listado no existe, devuelve `404`.

Ejemplo: la segunda página de 5 franquicias.

```
GET /api/v1/franchises?page=1&size=5
```

### Reglas y códigos de respuesta

- `name` es obligatorio y no puede estar en blanco; `stock` es obligatorio y no puede ser negativo.
- Los identificadores son UUID.
- Crear devuelve `201`; eliminar devuelve `204`.
- `404` si la franquicia, la sucursal o el producto no existen.
- `400` si la petición no es válida, incluidos los parámetros de paginación fuera de rango.
- `409` si el nombre ya existe: el nombre de una franquicia es único; el de un producto es único dentro de su sucursal.
- `409` al eliminar una franquicia o sucursal que todavía tiene elementos dependientes.
- Los errores se devuelven en formato `ProblemDetail`.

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
```

Colecciones de MongoDB: `franchises`, `branches` (con `franchiseId`) y `products` (con `branchId`).

## Tests

```bash
./gradlew test        # Linux / macOS
gradlew.bat test      # Windows
```

Los tests de integración levantan un MongoDB real con Testcontainers (`mongo:9.0`), por lo que **Docker debe estar en ejecución**. No usan tu MongoDB local ni Atlas: cada ejecución crea y destruye su propia base.
