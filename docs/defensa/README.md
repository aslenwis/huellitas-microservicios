# Huellitas: material para la defensa

Sistema de adopción de mascotas con microservicios (Config Server, Eureka, Gateway, 5 microservicios con Feign y Resilience4j, y frontend en Angular). Las bases de datos corren en Docker.

Contenido:

0. [Requerimientos](requerimientos.md) (funcionales, reglas de negocio, no funcionales, casos de uso y trazabilidad) y [prototipo](prototipo/prototipo.md) (wireframes de las pantallas)
1. [Puertos y conexiones](#1-puertos-y-conexiones)
2. [Diagrama de arquitectura](#2-diagrama-de-arquitectura)
3. [Modelo de datos por base](#3-modelo-de-datos-por-base)
4. [Diagrama de secuencia del flujo principal](#4-diagrama-de-secuencia-del-flujo-principal)
5. [Diagramas de clases por microservicio](diagramas-de-clases.md)
6. [Colección de Postman](#6-colección-de-postman)
7. [Validación de datos y pruebas unitarias](#7-validación-de-datos-y-pruebas-unitarias)

Los diagramas están en Mermaid: GitHub los dibuja solos. Para exportarlos como imagen, pegar el bloque en <https://mermaid.live>.

---

## 1. Puertos y conexiones

**Infraestructura**

| Componente | Puerto | Qué hace |
|---|---|---|
| ms-config-server | 7070 | Lee `config-data/` desde GitHub (`huellitas-microservicios`) y la entrega a cada servicio. Basic Auth `root` / `123456` |
| ms-eureka-server | 8761 | Registro de servicios: cada microservicio se registra con su nombre y su dirección |
| ms-gateway-server | 8080 | Única puerta de entrada. Rutas `lb://` hacia Eureka y CORS para Angular |
| huellitas-frontend (Angular) | 4200 | Solo conoce al Gateway (`apiUrl: http://localhost:8080`) |

**Microservicios de negocio y sus bases (cada servicio con su propia base, en su propio contenedor)**

| Servicio | Puerto | Ruta en el Gateway | Motor | Contenedor | Puerto host → contenedor | Base | Feign hacia |
|---|---|---|---|---|---|---|---|
| ms-mascota-service | 8081 (`${PORT:8081}`; extras con `PORT=0`) | `/mascota/**` | PostgreSQL 17.9 | `postgres-mascota` | 5433 → 5432 | `ms_mascota` | — |
| ms-adoptante-service | 8082 | `/adoptante/**` | MySQL 8.4 | `mysql-adoptante` | 3307 → 3306 | `ms_adoptante` | — |
| ms-adopcion-service | 8083 | `/adopcion/**` | PostgreSQL 17.9 | `postgres-adopcion` | 5434 → 5432 | `ms_adopcion` | mascota (GET, PUT estado en lote), adoptante (GET) |
| ms-veterinaria-service | 8084 | `/veterinaria/**` | MySQL 8.4 | `mysql-veterinaria` | 3308 → 3306 | `ms_veterinaria` | mascota (GET) |
| ms-seguimiento-service | 8085 | `/seguimiento/**` | MongoDB 8.0 | `mongo-seguimiento` | 27017 → 27017 | `ms_seguimiento` | adopción (GET) |

- **¿Por qué puertos del host distintos?** Dentro de cada contenedor la base usa su puerto normal (5432, 3306), pero en Windows dos contenedores no pueden publicar el mismo puerto del host. Además, el 3306 lo ocupa un MySQL instalado localmente.
- **Credenciales:** PostgreSQL `postgres` / `12345678`; MySQL `root` / `12345678`; MongoDB sin autenticación (entorno local).
- **¿Dónde está la configuración de cada servicio?** El `application.yml` local solo tiene el nombre, el perfil (`development`) y `spring.config.import: optional:configserver:http://root:123456@localhost:7070`. El puerto, el datasource, Swagger (`/doc/swagger-ui.html`), Eureka y Resilience4j están en `config-data/<nombre>-development.yml`, en GitHub.
- **Orden de arranque:** Docker → config → eureka → microservicios → gateway → `ng serve`.

---

## 2. Diagrama de arquitectura

```mermaid
flowchart TB
    U(["Usuario<br/>navegador"]) --> FE["huellitas-frontend<br/>Angular · 4200"]
    FE -- "HTTP + CORS<br/>X-Request-Id, X-Client" --> GW

    subgraph INFRA["Infraestructura"]
        direction LR
        GH[("GitHub<br/>config-data/")] -. "lee yml" .-> CS["ms-config-server<br/>7070"]
        GW["ms-gateway-server<br/>8080"]
        EU["ms-eureka-server<br/>8761"]
    end

    CS -. "configuración<br/>al arrancar" .-> NEG
    GW -. "¿dónde está?" .-> EU
    NEG -. "se registran" .-> EU

    subgraph NEG["Microservicios de negocio"]
        MA["ms-mascota-service<br/>8081 (+ instancias PORT=0)"]
        AT["ms-adoptante-service<br/>8082"]
        AD["ms-adopcion-service<br/>8083"]
        VE["ms-veterinaria-service<br/>8084"]
        SE["ms-seguimiento-service<br/>8085"]
    end

    GW -- "/mascota/** lb://" --> MA
    GW -- "/adoptante/** lb://" --> AT
    GW -- "/adopcion/** lb://" --> AD
    GW -- "/veterinaria/** lb://" --> VE
    GW -- "/seguimiento/** lb://" --> SE

    AD == "Feign GET, PUT estado en lote" ==> MA
    AD == "Feign GET" ==> AT
    VE == "Feign GET" ==> MA
    SE == "Feign GET" ==> AD

    subgraph DOCKER["Docker (docker-compose.yml)"]
        DB1[("PostgreSQL<br/>ms_mascota · 5433")]
        DB2[("MySQL<br/>ms_adoptante · 3307")]
        DB3[("PostgreSQL<br/>ms_adopcion · 5434")]
        DB4[("MySQL<br/>ms_veterinaria · 3308")]
        DB5[("MongoDB<br/>ms_seguimiento · 27017")]
    end

    MA --> DB1
    AT --> DB2
    AD --> DB3
    VE --> DB4
    SE --> DB5
```

**Cómo leerlo:**
- Las líneas punteadas son de infraestructura: la configuración sale de GitHub hacia cada servicio, y los servicios se registran en Eureka.
- Las líneas normales son peticiones HTTP: el Gateway enruta con `lb://`, es decir, busca el servicio en Eureka y el LoadBalancer reparte entre sus instancias.
- Las líneas gruesas son las llamadas entre servicios con OpenFeign. Cada cliente Feign tiene un fallback (Circuit Breaker de Resilience4j).
- **Sin ciclos:** mascota y adoptante no llaman a nadie. Seguimiento declara un solo cliente Feign (hacia adopción); los datos de la mascota y del adoptante ya los trae la respuesta de adopción.

---

## 3. Modelo de datos por base

Cada microservicio tiene su propia base. **No hay claves foráneas entre bases** (sí dentro de una misma base, como `detalle_adopcion → adopcion`): una referencia a otro servicio es solo un ID (`mascota_id`, `adoptante_id`, `adopcionId`), y el objeto completo se obtiene por Feign al consultar (campo `@Transient`, que no es columna). Las tablas las crea Hibernate (`ddl-auto: update`) a partir de las entidades.

### 3.1 `ms_mascota` (PostgreSQL, puerto 5433)

```mermaid
erDiagram
    MASCOTA {
        integer id PK "generated by default as identity"
        varchar nombre
        varchar especie
        varchar raza
        integer edad
        varchar sexo
        varchar foto_url "solo el enlace a la imagen"
        varchar estado "CHECK: DISPONIBLE | ADOPTADA"
    }
```

### 3.2 `ms_adoptante` (MySQL, puerto 3307)

```mermaid
erDiagram
    ADOPTANTE {
        int id PK "AUTO_INCREMENT"
        varchar dni UK "varchar(8), UNIQUE"
        varchar nombres
        varchar apellidos
        varchar telefono
        varchar correo
        varchar direccion
    }
```

### 3.3 `ms_adopcion` (PostgreSQL, puerto 5434)

```mermaid
erDiagram
    ADOPCION ||--|{ DETALLE_ADOPCION : "tiene 1 o más mascotas"
    ADOPCION {
        integer id PK "generated by default as identity"
        integer adoptante_id "ID en ms_adoptante (sin FK)"
        date fecha "la pone el servicio al crear"
        varchar estado "CHECK: PENDIENTE | APROBADA | RECHAZADA"
        varchar observacion
    }
    DETALLE_ADOPCION {
        integer id PK "generated by default as identity"
        integer adopcion_id FK "cabecera (misma base: sí hay FK)"
        integer mascota_id "ID en ms_mascota (sin FK)"
    }
```

**Adopción múltiple (cabecera-detalle).** Es el mismo modelo que una venta con su detalle o un carrito de compras: `adopcion` es la cabecera (quién adopta, cuándo, en qué estado) y `detalle_adopcion` tiene una fila por cada mascota. Una adopción de una sola mascota es una cabecera con un solo detalle. Entre estas dos tablas sí hay clave foránea, porque están en la misma base; hacia `ms_mascota` solo se guarda el ID.

> La tabla `adopcion` conserva una columna antigua `mascota_id` sin uso: es de la versión con una sola mascota por solicitud. Esos registros se copiaron a `detalle_adopcion`.

### 3.4 `ms_veterinaria` (MySQL, puerto 3308)

```mermaid
erDiagram
    CONTROL {
        int id PK "AUTO_INCREMENT"
        int mascota_id "ID en ms_mascota (sin FK)"
        date fecha
        enum tipo "VACUNA | DESPARASITACION | CONSULTA | ESTERILIZACION"
        varchar descripcion
        varchar veterinario
    }
```

### 3.5 `ms_seguimiento` (MongoDB, puerto 27017), colección `seguimiento`

```mermaid
erDiagram
    SEGUIMIENTO ||--o{ VISITA : "lista embebida (mismo documento)"
    SEGUIMIENTO {
        ObjectId _id PK "String en Java"
        int adopcionId "ID en ms_adopcion (sin FK)"
        date fechaInicio
        array visitas
    }
    VISITA {
        date fecha
        string estado "BUENO | REGULAR | PREOCUPANTE"
        string nota
    }
```

Así se ve un documento real (`db.seguimiento.find()`):

```json
{
  "_id": ObjectId("6b20cf75bf20b536987df677"),
  "adopcionId": 2,
  "fechaInicio": ISODate("2026-12-15T05:00:00Z"),
  "visitas": [
    { "fecha": ISODate("2026-12-15T05:00:00Z"), "estado": "BUENO",   "nota": "Se adapta bien" },
    { "fecha": ISODate("2027-01-15T05:00:00Z"), "estado": "REGULAR", "nota": "Bajo de peso" }
  ],
  "_class": "com.ejemplo.msseguimiento.entity.Seguimiento"
}
```

**¿Por qué MongoDB aquí?** Cada seguimiento tiene un número variable de visitas que siempre se lee completo. En SQL serían dos tablas (`seguimiento` y `visita`) unidas con JOIN. En MongoDB es **un solo documento con la lista embebida**: se lee y se guarda de una vez. `Visita` no tiene id ni repositorio porque no existe fuera de su seguimiento.

### 3.6 Relaciones lógicas entre servicios (no son FK)

```mermaid
flowchart LR
    M["mascota.id<br/>(ms_mascota)"]
    A["adoptante.id<br/>(ms_adoptante)"]
    AD["adopcion + detalle_adopcion<br/>adoptante_id, mascota_id<br/>(ms_adopcion)"]
    C["control<br/>mascota_id<br/>(ms_veterinaria)"]
    S["seguimiento<br/>adopcionId<br/>(ms_seguimiento)"]
    AD -. "1 o más mascotas (detalle)" .-> M
    AD -. "1 adoptante" .-> A
    C -. "1 mascota" .-> M
    S -. "1 adopción APROBADA (máx. 1 seguimiento)" .-> AD
```

La integridad no la garantiza la base de datos: la valida el servicio por Feign al crear el registro. Por ejemplo, ms-adopcion comprueba que cada mascota exista y esté `DISPONIBLE`, y ms-seguimiento que la adopción esté `APROBADA`.

---

## 4. Diagrama de secuencia del flujo principal

### 4.1 Crear una solicitud con varias mascotas y aprobarla

```mermaid
sequenceDiagram
    autonumber
    actor U as Usuario
    participant FE as Angular (4200)
    participant GW as Gateway (8080)
    participant EU as Eureka (8761)
    participant AD as ms-adopcion (8083)
    participant MA as ms-mascota (8081)
    participant AT as ms-adoptante (8082)
    participant DBA as PostgreSQL ms_adopcion
    participant DBM as PostgreSQL ms_mascota

    Note over FE,GW: Interceptors: agregan X-Request-Id y X-Client.<br/>Antes, el navegador hace el preflight OPTIONS (CORS)

    U->>FE: Agrega varias mascotas al "carrito" y pulsa Registrar
    FE->>GW: POST /adopcion {adoptanteId, detalles:[{mascotaId},…]}
    GW->>EU: ¿instancias de ms-adopcion-service?
    EU-->>GW: localhost:8083
    GW->>AD: POST /adopcion
    AD->>AT: Feign GET /adoptante/{id}
    AT-->>AD: Adoptante
    loop por cada mascota del detalle
        AD->>MA: Feign GET /mascota/{id}
        MA->>DBM: SELECT mascota
        MA-->>AD: Mascota (debe estar DISPONIBLE y no repetirse)
    end
    AD->>DBA: INSERT adopcion (PENDIENTE) + INSERT detalle_adopcion ×N<br/>(una sola transacción, cascade)
    DBA-->>AD: ids generados
    AD-->>GW: 200 Adopcion (con mascotas y adoptante)
    GW-->>FE: 200 + X-Gateway
    FE-->>U: "Solicitud registrada como PENDIENTE con N mascota(s)"

    U->>FE: Aprobar
    FE->>GW: PUT /adopcion/{id}/aprobar
    GW->>AD: PUT /adopcion/{id}/aprobar
    AD->>DBA: SELECT adopcion + detalles (debe estar PENDIENTE)
    loop por cada mascota
        AD->>MA: Feign GET /mascota/{id} (¿sigue DISPONIBLE?)
        MA-->>AD: DISPONIBLE
    end
    Note over AD,DBM: Saga, paso 1: transacción local en ms_mascota
    AD->>MA: Feign PUT /mascota/estado {ids, estado: ADOPTADA}
    MA->>DBM: UPDATE mascota ×N (@Transactional: todas o ninguna)
    MA-->>AD: lista de mascotas ADOPTADA
    Note over AD,DBA: Saga, paso 2: transacción local en ms_adopcion
    AD->>DBA: UPDATE adopcion SET estado='APROBADA'
    alt el guardado falla
        AD->>MA: Compensación: PUT /mascota/estado {ids, estado: DISPONIBLE}
        AD-->>GW: 500 "las mascotas volvieron a DISPONIBLE"
    else todo bien
        AD-->>GW: 200 Adopcion APROBADA
        GW-->>FE: 200
        FE-->>U: "Solicitud APROBADA: N mascota(s) quedaron ADOPTADAS"
    end
```

**Por qué así (transacción múltiple entre microservicios):**
- **Crear** toca una sola base (`ms_adopcion`): cabecera y detalles se guardan en **una transacción local**, gracias a `cascade = ALL`. O se guarda la solicitud completa o nada.
- **Aprobar** toca **dos bases** (`ms_mascota` y `ms_adopcion`). No existe una transacción que abarque dos microservicios, así que se usa el **patrón Saga**: una secuencia de transacciones locales, y si un paso falla, se deshacen los anteriores con una **compensación**.
  1. ms-mascota cambia todas las mascotas en una sola transacción (`@Transactional`). Si una ya fue adoptada por otra solicitud, no cambia ninguna y adopción responde 400.
  2. ms-adopcion guarda la solicitud `APROBADA`. Si esto falla, compensa devolviendo las mascotas a `DISPONIBLE`.
- **Orden:** primero se marcan las mascotas y después la solicitud. Si `ms-mascota` está caído, el fallback devuelve una lista vacía y `ms-adopcion` responde 503 sin aprobar nada. Así nunca queda una solicitud `APROBADA` con mascotas todavía `DISPONIBLE`.
- **Un solo PUT en lote** en vez de uno por mascota: si fueran N llamadas y fallara la tercera, habría que compensar las dos primeras a mano. Con el lote, ms-mascota garantiza el "todo o nada" en su propia base.

### 4.2 Qué pasa si un servicio cae (Circuit Breaker)

```mermaid
sequenceDiagram
    autonumber
    participant FE as Angular
    participant GW as Gateway
    participant AD as ms-adopcion
    participant CB as Circuit Breaker<br/>(Resilience4j)
    participant AT as ms-adoptante (caído)

    FE->>GW: GET /adopcion
    GW->>AD: GET /adopcion
    AD->>CB: Feign GET /adoptante/{id}
    CB-xAT: llamada falla / supera 3 s
    CB-->>AD: AdoptanteFeignFallback → nombres = "Servicio no disponible"
    AD-->>GW: 200 lista (adoptante = "Servicio no disponible")
    GW-->>FE: 200: la página carga igual
    Note over CB: Si falla ≥ 50 % de las últimas llamadas (mín. 5),<br/>el circuito se ABRE 10 s y responde el fallback sin llamar
```

- En un **GET**, el fallback permite mostrar la lista aunque un servicio esté caído.
- En una **operación que depende del otro servicio** (crear, aprobar), el servicio detecta el fallback y responde **503** con un mensaje.
- `dismiss404 = true` en los clientes Feign hace que un 404 (el registro no existe) llegue como `null` y no como error. Así "no existe" (400) no se confunde con "servicio caído" (503).

#### Cómo verlo en la demostración

**Dónde se ve el código HTTP:**
- En el navegador: F12 → **Network** → columna *Status*.
- En F12 → **Console**: el `errorInterceptor` escribe `MÉTODO url -> código` en cada error.
- En Postman o Swagger, junto a la respuesta.

**Tres casos distintos (ejemplo: apagar `ms-adoptante-service`):**

| Acción | Quién responde | Código | Qué se ve en la web |
|---|---|---|---|
| Abrir **Adoptantes** | El **Gateway**: `lb://ms-adoptante-service` no tiene instancias en Eureka | **503** | Aviso rojo "Servicio no disponible, intente en unos segundos" |
| Abrir **Solicitudes** (GET `/adopcion`) | `ms-adopcion`: la llamada Feign falla y el **Circuit Breaker** devuelve el fallback | **200** | La lista carga; el adoptante dice "Servicio no disponible" |
| **Registrar** una solicitud (POST `/adopcion`) | `ms-adopcion` detecta el fallback y no puede validar | **503** con mensaje | Aviso rojo "ms-adoptante-service no disponible" |

- **El fallback no es un error HTTP:** es un 200 con datos de reemplazo. Por eso la página de solicitudes sigue funcionando aunque adoptante esté caído; el fallo no se propaga a los demás servicios.
- **Después de apagar un servicio, conviene esperar:** Eureka tarda hasta unos 30–90 s en darlo de baja, y mientras tanto el Gateway todavía intenta enviarle peticiones.

**Cuándo aparece cada código de error:**

| Código | Cuándo | Ejemplo para mostrar |
|---|---|---|
| 400 | Regla de negocio no cumplida o dato inválido (el servicio responde con `message`) | Solicitud para una mascota `ADOPTADA`, con una mascota repetida o sin mascotas; aprobar dos veces; DNI de 7 dígitos (Bean Validation) |
| 404 | El registro pedido no existe | `GET /mascota/999999`; `POST /seguimiento/1/visita` (el id debe ser un ObjectId) |
| 409 | Dato duplicado | Adoptante con DNI repetido; segundo seguimiento de la misma adopción |
| 503 | Servicio no disponible (Gateway sin instancias, o dependencia caída al crear o aprobar) | Los casos de la tabla anterior |

La colección de Postman incluye estos casos con sus tests: "Buscar mascota inexistente (404)", "DNI repetido (409)", "Aprobar otra vez (400)", etc.

### 4.3 Seguimiento post-adopción

```mermaid
sequenceDiagram
    autonumber
    participant FE as Angular
    participant GW as Gateway
    participant SE as ms-seguimiento (8085)
    participant AD as ms-adopcion (8083)
    participant DB as MongoDB ms_seguimiento

    FE->>GW: POST /seguimiento {adopcionId}
    GW->>SE: POST /seguimiento
    SE->>AD: Feign GET /adopcion/{id}
    AD-->>SE: Adopcion APROBADA (ya trae sus mascotas y el adoptante)
    SE->>DB: ¿existsByAdopcionId?
    DB-->>SE: false
    SE->>DB: insert {adopcionId, fechaInicio, visitas: []}
    DB-->>SE: _id = ObjectId
    SE-->>FE: 200 Seguimiento (id String)

    FE->>GW: POST /seguimiento/{id}/visita {fecha, estado, nota}
    GW->>SE: POST /seguimiento/{id}/visita
    SE->>DB: findById → agrega la visita a la lista → save (mismo documento)
    SE-->>FE: 200 Seguimiento con sus visitas
```

---

## 5. Diagramas de clases

Están en [diagramas-de-clases.md](diagramas-de-clases.md), uno por microservicio.

---

## 6. Colección de Postman

Archivo: [`huellitas.postman_collection.json`](huellitas.postman_collection.json). Se importa en Postman con *Import*.

- Tiene 50 peticiones (77 pruebas) en 7 carpetas, en el orden del flujo: infraestructura → mascota → adoptante → adopción → veterinaria → seguimiento → limpieza.
- Variables de la colección: `gateway` (8080), `config` (7070) y `eureka` (8761). Cada POST guarda el ID creado (`mascotaId`, `adopcionId`, `seguimientoId`…) para las peticiones siguientes.
- Cada petición tiene *tests*: comprueban el código HTTP y los datos clave (por ejemplo, que al aprobar la mascota quede `ADOPTADA`). Con *Run collection* se ejecuta todo y se ve el resultado de cada test.
- Incluye los casos de error que conviene mostrar: DNI repetido (409), mascota inexistente (400), mascota no disponible (400), aprobar dos veces (400), seguimiento de una solicitud rechazada (400), seguimiento repetido (409) y datos inválidos (400: mascota sin nombre, DNI de 7 dígitos, control con fecha futura).
- "Solicitudes del adoptante" prueba `GET /adopcion/adoptante/{id}`: las mascotas que tiene una persona.
- La carpeta **6. Limpieza** borra lo que creó la colección. Si quieres conservar los datos para la presentación, no la ejecutes.

---

## 7. Validación de datos y pruebas unitarias

### 7.1 Validación en dos capas

| Capa | Cómo | Para qué |
|---|---|---|
| Angular | `Validators` en los formularios reactivos (`required`, `pattern`, `min`, `max`, `maxLength`) | Comodidad: el usuario ve el error antes de enviar |
| Backend | **Bean Validation**: anotaciones en la entidad (`@NotBlank`, `@Size`, `@Pattern`, `@Email`, `@Min`, `@Max`, `@PastOrPresent`) y `@Valid` en el `@RequestBody` del controller | Seguridad: a la API se puede llamar sin Angular (Postman, Swagger), así que la regla se revisa siempre en el servidor |

- Dependencia: `spring-boot-starter-validation` en el `pom.xml` de los 5 servicios.
- Si un dato no cumple, Spring lanza `MethodArgumentNotValidException`. La clase `ManejadorErrores` (`@RestControllerAdvice`, en `controller/`) la convierte en **400** con un `message` legible, por ejemplo `"El DNI debe tener exactamente 8 dígitos; El correo no tiene un formato válido"`. Tiene la misma forma que el error de Spring, así que el `errorInterceptor` de Angular lo muestra igual.
- Un JSON mal formado o un valor que no está en el enum (`"tipo": "OTRO"`) también responde 400 (`HttpMessageNotReadableException`).
- Las reglas de negocio que necesitan consultar otro servicio o la base (mascota `DISPONIBLE`, DNI repetido) siguen en el *service* con `ResponseStatusException`: una anotación no puede llamar por Feign.

| Entidad | Reglas |
|---|---|
| Mascota | nombre obligatorio (máx. 60); especie obligatoria; edad 0–30; sexo `Macho` o `Hembra`; `fotoUrl` vacía o `http(s)://` (máx. 255) |
| Adoptante | DNI de 8 dígitos; nombres y apellidos obligatorios; teléfono vacío o de 9 dígitos; correo con formato válido |
| Adopcion | `adoptanteId` obligatorio; al menos un detalle; cada detalle con `mascotaId` (`@Valid` en la lista); observación máx. 255 |
| Control | `mascotaId` y tipo obligatorios; fecha no futura; descripción y veterinario obligatorios |
| Seguimiento / Visita | `adopcionId` obligatorio; la visita lleva estado y nota (máx. 500) |

### 7.2 Pruebas unitarias (JUnit 5 + Mockito)

Prueban la lógica de una clase **sin levantar Spring, la base de datos ni los otros servicios**: Mockito crea *mocks* del repositorio y de los clientes Feign, y cada prueba decide qué responden.

| Clase de prueba | Pruebas | Qué cubre |
|---|---|---|
| `ms-adopcion-service` → `AdopcionServiceImplTest` | 13 | Carrito válido, sin mascotas, repetida, no disponible, inexistente (`null` por `dismiss404`), servicio caído (503); aprobar en lote, mascota caída (503), **compensación de la Saga** (lote `DISPONIBLE` y 500), aprobar dos veces, inexistente (404); rechazar; listar por adoptante |
| `ms-mascota-service` → `MascotaServiceImplTest` | 6 | Nueva = `DISPONIBLE`; editar conserva el estado; lote todo o nada (una ya adoptada o inexistente → no guarda ninguna); lote de compensación |
| `ms-adoptante-service` → `AdoptanteValidacionTest` | 5 | Reglas de Bean Validation del adoptante (DNI, nombres, correo, teléfono) |

Se ejecutan desde la carpeta de cada servicio:

```bash
./mvnw test -Dtest=AdopcionServiceImplTest
```

Total: **24 pruebas unitarias**, todas pasan. Las pruebas de integración (todo levantado, a través del Gateway) son las de Postman/Newman.

> `./mvnw test` sin `-Dtest` también ejecuta `contextLoads`, que levanta Spring completo y necesita el Config Server encendido.
