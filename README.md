# Huellitas – Sistema de Adopción de Mascotas

Proyecto final del curso de **Ingeniería de Software** (Escuela Profesional de Ingeniería de Software y Sistemas, Universidad Nacional de Juliaca).

Un refugio registra mascotas; las personas se registran como adoptantes y envían solicitudes de adopción; el refugio las aprueba o rechaza. Las mascotas tienen controles veterinarios y cada adopción aprobada tiene un seguimiento con visitas.

El sistema está hecho con **microservicios** (Spring Boot + Spring Cloud) y un frontend en **Angular**. Cada microservicio tiene su propia base de datos, y las bases corren en **Docker**.

---

## Arquitectura

```
Navegador ──► Angular (4200) ──► Gateway (8080) ──► microservicios ──► bases en Docker
                                     │
                     Config Server (7070) · Eureka (8761)
```

| Componente | Puerto | Base de datos (Docker) | Puerto de la base |
|---|---|---|---|
| ms-config-server | 7070 | — | — |
| ms-eureka-server | 8761 | — | — |
| ms-gateway-server | 8080 | — | — |
| ms-mascota-service | 8081 | PostgreSQL `ms_mascota` | 5433 |
| ms-adoptante-service | 8082 | MySQL `ms_adoptante` | 3307 |
| ms-adopcion-service | 8083 | PostgreSQL `ms_adopcion` | 5434 |
| ms-veterinaria-service | 8084 | MySQL `ms_veterinaria` | 3308 |
| ms-seguimiento-service | 8085 | MongoDB `ms_seguimiento` | 27017 |
| huellitas-frontend | 4200 | — | — |

- **Config Server:** entrega la configuración de cada servicio. La lee de la carpeta `config-data/` de este repositorio en GitHub.
- **Eureka:** directorio donde cada servicio se registra con su dirección.
- **Gateway:** única puerta de entrada. Recibe `/mascota/**`, `/adoptante/**`, `/adopcion/**`, `/veterinaria/**` y `/seguimiento/**` y los reenvía al servicio correcto.
- **Adopción múltiple:** una solicitud tiene una cabecera (adoptante, fecha, estado) y un detalle con una o varias mascotas. Al aprobar, ms-mascota cambia todas en una sola transacción; si después falla guardar la solicitud, ms-adopcion compensa devolviéndolas a `DISPONIBLE` (patrón Saga).
- **Feign + Circuit Breaker:** adopción consulta a mascota y adoptante; veterinaria consulta a mascota; seguimiento consulta a adopción. Si el servicio consultado está caído, responde un *fallback* ("Servicio no disponible").

Más detalle (modelo de datos, diagramas de clases y de secuencia) en [`docs/defensa/README.md`](docs/defensa/README.md).

---

## Requisitos

Instala esto en tu computadora:

| Programa | Versión | Para qué |
|---|---|---|
| [Git](https://git-scm.com/) | cualquiera reciente | clonar el repositorio |
| [Java JDK](https://adoptium.net/) | **17** | ejecutar los servicios Spring Boot |
| [Docker Desktop](https://www.docker.com/products/docker-desktop/) | cualquiera reciente | levantar las 5 bases de datos |
| [Node.js](https://nodejs.org/) | **22.12 o superior** | ejecutar el frontend Angular |
| IntelliJ IDEA (opcional) | Community o Ultimate | abrir y ejecutar los servicios cómodamente |

No necesitas instalar Maven: cada servicio trae su propio `mvnw` (Maven Wrapper). Tampoco necesitas instalar PostgreSQL, MySQL ni MongoDB: corren en Docker.

Comprueba las versiones:

```powershell
java -version
node -v
docker -v
```

---

## Puesta en marcha

### 1. Clonar el repositorio

```powershell
git clone https://github.com/aslenwis/huellitas-microservicios.git
cd huellitas-microservicios
```

### 2. Levantar las bases de datos (Docker)

Abre Docker Desktop y espera a que diga que está corriendo. Luego, en la raíz del proyecto:

```powershell
docker compose up -d
```

Comprueba que están los 5 contenedores (`postgres-mascota`, `mysql-adoptante`, `postgres-adopcion`, `mysql-veterinaria`, `mongo-seguimiento`):

```powershell
docker ps
```

Las bases se crean solas la primera vez y las tablas las crea cada servicio al arrancar (`ddl-auto: update`). Los datos se guardan en carpetas locales (`postgres-mascota/`, `mysql-adoptante/`, …) que no se suben a GitHub.

> Si ya tienes ocupados los puertos 5433, 5434, 3307, 3308 o 27017 (por ejemplo, contenedores de otro proyecto), detenlos antes con `docker compose down` en ese otro proyecto.

### 3. Arrancar los servicios de Spring Boot (en este orden)

El orden importa: los demás servicios piden su configuración al Config Server y se registran en Eureka.

1. `ms-config-server` (7070)
2. `ms-eureka-server` (8761)
3. Los 5 microservicios: `ms-mascota-service`, `ms-adoptante-service`, `ms-adopcion-service`, `ms-veterinaria-service`, `ms-seguimiento-service`
4. `ms-gateway-server` (8080)

Espera a que cada uno termine de arrancar (en la consola aparece `Started ...Application`) antes de lanzar el siguiente grupo.

**Opción A: IntelliJ IDEA**

1. *File → Open* y elige la carpeta del proyecto. Abre cada `pom.xml` de los servicios como proyecto Maven (clic derecho → *Add as Maven Project*) si no los detecta solo.
2. Activa *Settings → Build, Execution, Deployment → Compiler → Annotation Processors → Enable annotation processing* (lo necesita Lombok).
3. Ejecuta la clase `...Application` de cada servicio en el orden de arriba.

**Opción B: terminal (una ventana de PowerShell por servicio)**

```powershell
cd ms-config-server
.\mvnw.cmd spring-boot:run
```

Repite en otra ventana con `ms-eureka-server`, luego con cada microservicio y al final con `ms-gateway-server`. La primera vez Maven descarga las dependencias y tarda unos minutos.

### 4. Arrancar el frontend Angular

```powershell
cd huellitas-frontend
npm install
npm start
```

Abre **http://localhost:4200**. El frontend solo habla con el Gateway (`http://localhost:8080`).

---

## Comprobar que todo funciona

| Qué | Dirección |
|---|---|
| Frontend | http://localhost:4200 |
| Panel de Eureka (deben aparecer los 6 servicios registrados) | http://localhost:8761 |
| Configuración de un servicio (usuario `root`, contraseña `123456`) | http://localhost:7070/ms-mascota-service/development |
| Una petición a través del Gateway | http://localhost:8080/mascota |
| Swagger de cada servicio | http://localhost:8081/doc/swagger-ui.html (cambia el puerto: 8082, 8083, 8084, 8085) |

> **Primer uso:** la primera llamada entre servicios puede tardar más de 3 segundos y mostrar "Servicio no disponible" (el *fallback*). Recarga la página y ya responde normal.

### Pruebas con Postman

En `docs/defensa/huellitas.postman_collection.json` hay una colección con 50 peticiones y sus tests. En Postman: *Import* → elige el archivo → *Run collection*. Debe ejecutarse con todo el sistema levantado.

### Pruebas unitarias

No necesitan Docker ni otros servicios (usan Mockito). Desde la carpeta del servicio:

```powershell
.\mvnw test -Dtest=AdopcionServiceImplTest
```

Hay 24: `AdopcionServiceImplTest` (13, incluye la compensación de la Saga), `MascotaServiceImplTest` (6) y `AdoptanteValidacionTest` (5). Detalle en [docs/defensa/README.md](docs/defensa/README.md#7-validación-de-datos-y-pruebas-unitarias).

---

## Flujo para probar en la web

1. **Mascotas:** registra una mascota (queda `DISPONIBLE`). En `fotoUrl` puedes pegar el enlace de una imagen.
2. **Adoptantes:** registra un adoptante (el DNI no se puede repetir).
3. **Solicitudes:** elige el adoptante y agrega una o varias mascotas a la solicitud (como un carrito); al registrarla queda `PENDIENTE`. Pulsa **Aprobar**: la solicitud pasa a `APROBADA` y **todas** sus mascotas a `ADOPTADA` (todo o nada). O **Rechazar**.
4. **Veterinaria:** registra controles o vacunas de una mascota.
5. **Seguimiento:** inicia el seguimiento de una adopción aprobada y agrégale visitas.

---

## Problemas frecuentes

| Síntoma | Causa y solución |
|---|---|
| Un servicio arranca en el puerto 8080 y choca con el Gateway | El Config Server no estaba levantado cuando arrancó. Levanta primero `ms-config-server` y reinicia el servicio. |
| `Connection refused` a la base de datos | Docker Desktop no está corriendo o falta `docker compose up -d`. |
| `port is already allocated` al levantar Docker | Otro contenedor o programa usa ese puerto. Detenlo o cambia el puerto del host en `docker-compose.yml` y en `config-data/`. |
| El frontend muestra "Servicio no disponible" | El servicio consultado no ha arrancado o aún no se registró en Eureka (espera unos 30 s), o es la primera llamada (recarga). |
| 503 desde el Gateway | El servicio no está registrado en Eureka. Revisa http://localhost:8761. |
| Errores de Lombok (`getX()` no existe) en IntelliJ | Activa *Enable annotation processing* y haz *Build → Rebuild Project*. |
| `ng` o `npm` falla | Revisa que Node.js sea 22.12 o superior. |

---

## Cambiar la configuración

El Config Server lee `config-data/` **desde GitHub, no desde tu disco**, apuntando a este repositorio (`ms-config-server/src/main/resources/application.yml`). Para ejecutar el proyecto no tienes que cambiar nada.

Si quieres modificar la configuración (puertos, contraseñas, rutas del Gateway):

1. Haz un *fork* del repositorio en tu cuenta de GitHub.
2. Cambia la `uri` en `ms-config-server/src/main/resources/application.yml` por la de tu fork.
3. Edita el archivo en `config-data/`, haz commit y push, y reinicia el servicio afectado.

---

## Estructura del repositorio

```
huellitas-microservicios/
├── docker-compose.yml          # las 5 bases de datos
├── config-data/                # configuración de cada servicio (la lee el Config Server)
├── ms-config-server/           # 7070
├── ms-eureka-server/           # 8761
├── ms-gateway-server/          # 8080
├── ms-mascota-service/         # 8081 · PostgreSQL
├── ms-adoptante-service/       # 8082 · MySQL
├── ms-adopcion-service/        # 8083 · PostgreSQL · Feign → mascota, adoptante
├── ms-veterinaria-service/     # 8084 · MySQL · Feign → mascota
├── ms-seguimiento-service/     # 8085 · MongoDB · Feign → adopción
├── huellitas-frontend/         # Angular, 4200
└── docs/
    ├── defensa/                # diagramas, modelo de datos y colección de Postman
    └── guias/                  # guías del curso
```

## Tecnologías

Java 17 · Spring Boot 4.1.2 · Spring Cloud 2025.1.4 (Config, Eureka, Gateway, OpenFeign, Resilience4j, LoadBalancer) · Spring Data JPA y MongoDB · springdoc-openapi (Swagger) · Lombok · Angular 22 · Docker (PostgreSQL 17, MySQL 8.4, MongoDB 8).
