# Franchise Manager

API REST para administrar **franquicias**, sus **sucursales** y los **productos** de cada sucursal.
Una franquicia tiene un nombre y sucursales; una sucursal tiene un nombre y productos; un producto tiene un nombre y una cantidad de stock.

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
- Docker (para MongoDB con `docker compose` y para ejecutar los tests)

## Ejecutar en local

1. **Configurar las variables de entorno.** Copia `.env.example` como `.env` y cambia los valores:

   ```bash
   cp .env.example .env
   ```

   | Variable | Descripción |
   |---|---|
   | `MONGODB_USERNAME` | Usuario root que crea el contenedor de MongoDB |
   | `MONGODB_PASSWORD` | Clave del usuario root |
   | `MONGODB_DATABASE` | Nombre de la base de datos (por defecto `franchise_manager`) |
   | `MONGODB_URI` | URI de conexión, con usuario y clave dentro y `authSource=admin` |
   | `SEED_ENABLED` | `true` carga franquicias, sucursales y productos de prueba al arrancar (por defecto `false`) |

   El usuario y la clave de `MONGODB_URI` deben ser los mismos de `MONGODB_USERNAME` y `MONGODB_PASSWORD`.
   Si la clave tiene caracteres especiales, codifícalos (URL encoding) dentro de la URI.
   `.env` está en `.gitignore`: no se sube al repositorio.

2. **Levantar MongoDB:**

   ```bash
   docker compose up -d
   ```

   Publica el puerto `27017` solo en `127.0.0.1`, guarda los datos en el volumen `mongo-data` y define un healthcheck.

3. **Arrancar la aplicación** (desde la raíz del proyecto, para que lea el `.env`):

   ```bash
   ./gradlew bootRun        # Linux / macOS
   gradlew.bat bootRun      # Windows
   ```

   Al arrancar, Flamingock aplica las migraciones del paquete `changes` (colecciones, validadores e índices).

4. **Probar la API.** La raíz (`/`) redirige a Swagger UI (`/swagger-ui.html`).

### Ejecutar la aplicación con Docker

El `Dockerfile` construye la aplicación (build multi-etapa con `eclipse-temurin:21`) y `docker-compose.yaml` define el servicio `franchise-app` en el perfil `app`. Con el `.env` del paso 1:

```bash
docker compose --profile app up -d --build
```

Levanta MongoDB y la aplicación, que queda en `http://localhost:8080` (Swagger UI en `/swagger-ui.html`). Dentro de la red de compose la aplicación usa el host `franchise-mongo-db` en lugar de `localhost`, y toma el usuario y la clave de `MONGODB_USERNAME` y `MONGODB_PASSWORD`.

Para detenerlo: `docker compose --profile app down`.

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
```

Colecciones de MongoDB: `franchises`, `branches` (con `franchiseId`) y `products` (con `branchId`).

## Tests

```bash
./gradlew test        # Linux / macOS
gradlew.bat test      # Windows
```

Los tests de integración levantan un MongoDB real con Testcontainers (`mongo:9.0`), por lo que **Docker debe estar en ejecución**.
