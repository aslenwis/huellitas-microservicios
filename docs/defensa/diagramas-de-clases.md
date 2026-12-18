# Diagramas de clases por microservicio

Todos los microservicios siguen las mismas capas (como en las guías del curso):

| Capa | Paquete | Responsabilidad |
|---|---|---|
| Controller | `controller/` | Recibe HTTP (`@RestController`) y responde con `ResponseEntity`; el body se valida con `@Valid` |
| Manejo de errores | `controller/ManejadorErrores` | `@RestControllerAdvice`: convierte un dato inválido (Bean Validation) o un JSON mal formado en **400** con un `message` legible |
| Service | `service/` (interfaz) + `service/impl/` (`@Service`) | Reglas de negocio y llamadas Feign |
| Repository | `repository/` | Acceso a datos: `JpaRepository` (SQL) o `MongoRepository` (Mongo) |
| Entity | `entity/` | Tabla (`@Entity`) o documento (`@Document`), más los enums |
| DTO | `dto/` | Copia de los datos de otro servicio; no se guarda |
| Feign | `feign/` | Cliente HTTP declarativo (`@FeignClient`) + su fallback (`@Component`) |

Paquete base `com.ejemplo.<servicio>`. Lombok (`@Data`, `@RequiredArgsConstructor`) genera getters, setters y constructores; en los diagramas solo se muestran los atributos.

`ManejadorErrores` es igual en los 5 servicios; para no repetirlo se dibuja solo en ms-mascota-service. No lleva flecha porque nadie lo llama: Spring lo invoca cuando un controller lanza una excepción de validación.

Notación: `..|>` implementa, `--|>` extiende, `-->` usa (inyección por constructor), `..>` depende de o devuelve, `*--` contiene (composición).

---

## ms-mascota-service (`com.ejemplo.msmascota`)

```mermaid
classDiagram
    direction LR
    class MascotaController {
        <<RestController /mascota>>
        -MascotaService mascotaService
        -Environment environment
        +listar() ResponseEntity~List~Mascota~~
        +buscar(Integer id) ResponseEntity~Mascota~
        +guardar(Mascota m) ResponseEntity~Mascota~
        +actualizar(Integer id, Mascota m) ResponseEntity~Mascota~
        +cambiarEstado(Integer id, EstadoMascota estado) ResponseEntity~Mascota~
        +cambiarEstadoLote(CambioEstadoLote c) ResponseEntity~List~Mascota~~
        +eliminar(Integer id) ResponseEntity~Void~
    }
    class ManejadorErrores {
        <<RestControllerAdvice>>
        +validacion(MethodArgumentNotValidException ex) ResponseEntity~Map~
        +jsonInvalido(HttpMessageNotReadableException ex) ResponseEntity~Map~
    }
    class MascotaService {
        <<interface>>
        +listar() List~Mascota~
        +buscarPorId(Integer id) Optional~Mascota~
        +guardar(Mascota m) Mascota
        +actualizar(Integer id, Mascota m) Optional~Mascota~
        +cambiarEstado(Integer id, EstadoMascota e) Optional~Mascota~
        +cambiarEstadoLote(List~Integer~ ids, EstadoMascota e) List~Mascota~
        +eliminar(Integer id) void
    }
    class MascotaServiceImpl {
        <<Service>>
        -MascotaRepository mascotaRepository
        +cambiarEstadoLote(List~Integer~ ids, EstadoMascota e) List~Mascota~  «Transactional»
    }
    class CambioEstadoLote {
        <<DTO>>
        -List~Integer~ ids
        -EstadoMascota estado
    }
    class MascotaRepository {
        <<interface>>
    }
    class JpaRepository~Mascota, Integer~ {
        <<interface>>
    }
    class Mascota {
        <<Entity>>
        -Integer id
        -String nombre
        -String especie
        -String raza
        -Integer edad
        -String sexo
        -String fotoUrl
        -EstadoMascota estado
    }
    class EstadoMascota {
        <<enumeration>>
        DISPONIBLE
        ADOPTADA
    }
    MascotaController --> MascotaService
    MascotaServiceImpl ..|> MascotaService
    MascotaServiceImpl --> MascotaRepository
    MascotaRepository --|> JpaRepository~Mascota, Integer~
    MascotaServiceImpl ..> Mascota
    Mascota --> EstadoMascota
    MascotaController ..> CambioEstadoLote
    CambioEstadoLote --> EstadoMascota
```

`PUT /mascota/estado` recibe un `CambioEstadoLote` y cambia varias mascotas en **una sola transacción** (`@Transactional`): si una no existe o ya no está `DISPONIBLE`, no cambia ninguna. Lo usa ms-adopcion al aprobar una adopción múltiple.

---

## ms-adoptante-service (`com.ejemplo.msadoptante`)

```mermaid
classDiagram
    direction LR
    class AdoptanteController {
        <<RestController /adoptante>>
        -AdoptanteService adoptanteService
        +listar() ResponseEntity~List~Adoptante~~
        +buscar(Integer id) ResponseEntity~Adoptante~
        +guardar(Adoptante a) ResponseEntity~Adoptante~
        +actualizar(Integer id, Adoptante a) ResponseEntity~Adoptante~
        +eliminar(Integer id) ResponseEntity~Void~
    }
    class AdoptanteService {
        <<interface>>
        +listar() List~Adoptante~
        +buscarPorId(Integer id) Optional~Adoptante~
        +existeDni(String dni) boolean
        +guardar(Adoptante a) Adoptante
        +actualizar(Integer id, Adoptante a) Optional~Adoptante~
        +eliminar(Integer id) void
    }
    class AdoptanteServiceImpl {
        <<Service>>
        -AdoptanteRepository adoptanteRepository
    }
    class AdoptanteRepository {
        <<interface>>
        +existsByDni(String dni) boolean
    }
    class JpaRepository~Adoptante, Integer~ {
        <<interface>>
    }
    class Adoptante {
        <<Entity>>
        -Integer id
        -String dni  «unique»
        -String nombres
        -String apellidos
        -String telefono
        -String correo
        -String direccion
    }
    AdoptanteController --> AdoptanteService
    AdoptanteServiceImpl ..|> AdoptanteService
    AdoptanteServiceImpl --> AdoptanteRepository
    AdoptanteRepository --|> JpaRepository~Adoptante, Integer~
    AdoptanteServiceImpl ..> Adoptante
```

---

## ms-adopcion-service (`com.ejemplo.msadopcion`)

```mermaid
classDiagram
    direction LR
    class AdopcionController {
        <<RestController /adopcion>>
        -AdopcionService adopcionService
        +listar() ResponseEntity~List~Adopcion~~
        +buscar(Integer id) ResponseEntity~Adopcion~
        +listarPorAdoptante(Integer adoptanteId) ResponseEntity~List~Adopcion~~
        +crear(Adopcion a) ResponseEntity~Adopcion~
        +aprobar(Integer id) ResponseEntity~Adopcion~
        +rechazar(Integer id, String observacion) ResponseEntity~Adopcion~
        +eliminar(Integer id) ResponseEntity~Void~
    }
    class AdopcionService {
        <<interface>>
        +listar() List~Adopcion~
        +buscarPorId(Integer id) Optional~Adopcion~
        +listarPorAdoptante(Integer adoptanteId) List~Adopcion~
        +crear(Adopcion a) Adopcion
        +aprobar(Integer id) Adopcion
        +rechazar(Integer id, String observacion) Adopcion
        +eliminar(Integer id) void
    }
    class AdopcionServiceImpl {
        <<Service>>
        -AdopcionRepository adopcionRepository
        -MascotaFeign mascotaFeign
        -AdoptanteFeign adoptanteFeign
        -completar(Adopcion a) Adopcion
        -obtenerPendiente(Integer id) Adopcion
        -obtenerMascota(Integer id) Mascota
        -obtenerAdoptante(Integer id) Adoptante
    }
    class AdopcionRepository {
        <<interface>>
        +findByAdoptanteId(Integer adoptanteId) List~Adopcion~
    }
    class JpaRepository~Adopcion, Integer~ {
        <<interface>>
    }
    class Adopcion {
        <<Entity cabecera>>
        -Integer id
        -Integer adoptanteId
        -LocalDate fecha
        -EstadoAdopcion estado
        -String observacion
        -List~DetalleAdopcion~ detalles  «OneToMany»
        -Adoptante adoptante  «Transient»
    }
    class DetalleAdopcion {
        <<Entity detalle>>
        -Integer id
        -Integer mascotaId
        -Mascota mascota  «Transient»
    }
    class CambioEstadoLote {
        <<DTO>>
        -List~Integer~ ids
        -String estado
    }
    class EstadoAdopcion {
        <<enumeration>>
        PENDIENTE
        APROBADA
        RECHAZADA
    }
    class MascotaFeign {
        <<FeignClient ms-mascota-service>>
        +buscarPorId(Integer id) Mascota
        +cambiarEstadoLote(CambioEstadoLote c) List~Mascota~
    }
    class MascotaFeignFallback {
        <<Component>>
        +NO_DISPONIBLE$ String
    }
    class AdoptanteFeign {
        <<FeignClient ms-adoptante-service>>
        +buscarPorId(Integer id) Adoptante
    }
    class AdoptanteFeignFallback {
        <<Component>>
        +NO_DISPONIBLE$ String
    }
    class Mascota {
        <<DTO>>
        -Integer id
        -String nombre
        -String estado
        -String especie, raza, sexo, fotoUrl
        -Integer edad
    }
    class Adoptante {
        <<DTO>>
        -Integer id
        -String dni
        -String nombres, apellidos
        -String telefono, correo, direccion
    }
    AdopcionController --> AdopcionService
    AdopcionServiceImpl ..|> AdopcionService
    AdopcionServiceImpl --> AdopcionRepository
    AdopcionServiceImpl --> MascotaFeign
    AdopcionServiceImpl --> AdoptanteFeign
    AdopcionRepository --|> JpaRepository~Adopcion, Integer~
    MascotaFeignFallback ..|> MascotaFeign
    AdoptanteFeignFallback ..|> AdoptanteFeign
    Adopcion --> EstadoAdopcion
    Adopcion "1" *-- "1..*" DetalleAdopcion : detalles
    DetalleAdopcion --> Mascota
    Adopcion --> Adoptante
    MascotaFeign ..> Mascota
    MascotaFeign ..> CambioEstadoLote
    AdoptanteFeign ..> Adoptante
```

**Adopción múltiple (cabecera-detalle):** `Adopcion` es la cabecera de la solicitud y `DetalleAdopcion` tiene una fila por mascota (tabla `detalle_adopcion`, columna `adopcion_id`). La relación es `@OneToMany(cascade = ALL, orphanRemoval = true)` con `@JoinColumn`: la cabecera **compone** a sus detalles (rombo relleno), se guardan y se borran juntos en la misma transacción. Al aprobar, `AdopcionServiceImpl` llama una vez a `cambiarEstadoLote` y, si después falla el guardado, compensa con el mismo método y `DISPONIBLE` (patrón Saga).

`@EnableFeignClients` está en `MsAdopcionServiceApplication`. Cada `@FeignClient` tiene `name` igual al `spring.application.name` del otro servicio (así lo busca en Eureka), `fallback` y `dismiss404 = true`.

---

## ms-veterinaria-service (`com.ejemplo.msveterinaria`)

```mermaid
classDiagram
    direction LR
    class ControlController {
        <<RestController /veterinaria>>
        -ControlService controlService
        +listar() ResponseEntity~List~Control~~
        +listarPorMascota(Integer mascotaId) ResponseEntity~List~Control~~
        +buscar(Integer id) ResponseEntity~Control~
        +guardar(Control c) ResponseEntity~Control~
        +actualizar(Integer id, Control c) ResponseEntity~Control~
        +eliminar(Integer id) ResponseEntity~Void~
    }
    class ControlService {
        <<interface>>
        +listar() List~Control~
        +listarPorMascota(Integer mascotaId) List~Control~
        +buscarPorId(Integer id) Optional~Control~
        +guardar(Control c) Control
        +actualizar(Integer id, Control c) Optional~Control~
        +eliminar(Integer id) void
    }
    class ControlServiceImpl {
        <<Service>>
        -ControlRepository controlRepository
        -MascotaFeign mascotaFeign
        -completar(Control c) Control
        -validarMascota(Integer id) Mascota
    }
    class ControlRepository {
        <<interface>>
        +findByMascotaIdOrderByFechaDesc(Integer mascotaId) List~Control~
    }
    class JpaRepository~Control, Integer~ {
        <<interface>>
    }
    class Control {
        <<Entity>>
        -Integer id
        -Integer mascotaId
        -LocalDate fecha
        -TipoControl tipo
        -String descripcion
        -String veterinario
        -Mascota mascota  «Transient»
    }
    class TipoControl {
        <<enumeration>>
        VACUNA
        DESPARASITACION
        CONSULTA
        ESTERILIZACION
    }
    class MascotaFeign {
        <<FeignClient ms-mascota-service>>
        +buscarPorId(Integer id) Mascota
    }
    class MascotaFeignFallback {
        <<Component>>
        +NO_DISPONIBLE$ String
    }
    class Mascota {
        <<DTO>>
        -Integer id
        -String nombre
        -String estado
        -String especie, raza, sexo, fotoUrl
        -Integer edad
    }
    ControlController --> ControlService
    ControlServiceImpl ..|> ControlService
    ControlServiceImpl --> ControlRepository
    ControlServiceImpl --> MascotaFeign
    ControlRepository --|> JpaRepository~Control, Integer~
    MascotaFeignFallback ..|> MascotaFeign
    Control --> TipoControl
    Control --> Mascota
    MascotaFeign ..> Mascota
```

---

## ms-seguimiento-service (`com.ejemplo.msseguimiento`, MongoDB)

```mermaid
classDiagram
    direction LR
    class SeguimientoController {
        <<RestController /seguimiento>>
        -SeguimientoService seguimientoService
        +listar() ResponseEntity~List~Seguimiento~~
        +buscar(String id) ResponseEntity~Seguimiento~
        +buscarPorAdopcion(Integer adopcionId) ResponseEntity~Seguimiento~
        +crear(Seguimiento s) ResponseEntity~Seguimiento~
        +agregarVisita(String id, Visita v) ResponseEntity~Seguimiento~
        +eliminar(String id) ResponseEntity~Void~
    }
    class SeguimientoService {
        <<interface>>
        +listar() List~Seguimiento~
        +buscarPorId(String id) Optional~Seguimiento~
        +buscarPorAdopcion(Integer adopcionId) Optional~Seguimiento~
        +crear(Integer adopcionId) Seguimiento
        +agregarVisita(String id, Visita v) Optional~Seguimiento~
        +eliminar(String id) void
    }
    class SeguimientoServiceImpl {
        <<Service>>
        -SeguimientoRepository seguimientoRepository
        -AdopcionFeign adopcionFeign
        -completar(Seguimiento s) Seguimiento
    }
    class SeguimientoRepository {
        <<interface>>
        +existsByAdopcionId(Integer adopcionId) boolean
        +findByAdopcionId(Integer adopcionId) Optional~Seguimiento~
    }
    class MongoRepository~Seguimiento, String~ {
        <<interface>>
    }
    class Seguimiento {
        <<Document seguimiento>>
        -String id  «ObjectId»
        -Integer adopcionId
        -LocalDate fechaInicio
        -List~Visita~ visitas
        -Adopcion adopcion  «Transient»
    }
    class Visita {
        <<embebida>>
        -LocalDate fecha
        -EstadoVisita estado
        -String nota
    }
    class EstadoVisita {
        <<enumeration>>
        BUENO
        REGULAR
        PREOCUPANTE
    }
    class AdopcionFeign {
        <<FeignClient ms-adopcion-service>>
        +buscarPorId(Integer id) Adopcion
    }
    class AdopcionFeignFallback {
        <<Component>>
        +NO_DISPONIBLE$ String
    }
    class Adopcion {
        <<DTO>>
        -Integer id
        -Integer adoptanteId
        -LocalDate fecha
        -String estado
        -String observacion
        -List~DetalleAdopcion~ detalles
        -Adoptante adoptante
    }
    class DetalleAdopcion {
        <<DTO>>
        -Integer mascotaId
        -Mascota mascota
    }
    class Mascota {
        <<DTO>>
        -Integer id
        -String nombre, especie, fotoUrl
    }
    class Adoptante {
        <<DTO>>
        -Integer id
        -String dni, nombres, apellidos
        -String telefono, direccion
    }
    SeguimientoController --> SeguimientoService
    SeguimientoServiceImpl ..|> SeguimientoService
    SeguimientoServiceImpl --> SeguimientoRepository
    SeguimientoServiceImpl --> AdopcionFeign
    SeguimientoRepository --|> MongoRepository~Seguimiento, String~
    AdopcionFeignFallback ..|> AdopcionFeign
    Seguimiento "1" *-- "0..*" Visita : visitas
    Visita --> EstadoVisita
    Seguimiento --> Adopcion
    Adopcion --> DetalleAdopcion
    DetalleAdopcion --> Mascota
    Adopcion --> Adoptante
    AdopcionFeign ..> Adopcion
```

Diferencias con los servicios SQL:
- `@Document` en vez de `@Entity`.
- El id es `String` (ObjectId) y no `Integer` con `IDENTITY`.
- `MongoRepository` en vez de `JpaRepository`.
- `@Transient` es el de `org.springframework.data.annotation`, no el de JPA.
- `Seguimiento` **compone** a `Visita` (rombo relleno): las visitas viven dentro del documento y se borran con él.

---

## Infraestructura

```mermaid
classDiagram
    direction LR
    class MsConfigServerApplication {
        <<SpringBootApplication>>
        @EnableConfigServer
    }
    class MsEurekaServerApplication {
        <<SpringBootApplication>>
        @EnableEurekaServer
    }
    class MsGatewayServerApplication {
        <<SpringBootApplication>>
        rutas y CORS en el yml (sin código)
    }
```

El Gateway no tiene clases propias: las rutas `lb://`, `globalcors` y los `default-filters` están en `config-data/ms-gateway-server-development.yml`.
