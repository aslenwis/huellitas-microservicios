# Huellitas: especificación de requerimientos

Sistema de adopción de mascotas para un refugio. Este documento dice **qué** debe hacer el sistema (requerimientos funcionales), **con qué reglas** (reglas de negocio) y **con qué cualidades** (requerimientos no funcionales). Al final, una matriz enlaza cada requerimiento con el microservicio, el endpoint, la pantalla y la prueba de Postman que lo cumplen.

Contenido:

1. [Propósito y alcance](#1-propósito-y-alcance)
2. [Actores](#2-actores)
3. [Requerimientos funcionales](#3-requerimientos-funcionales)
4. [Reglas de negocio](#4-reglas-de-negocio)
5. [Requerimientos no funcionales](#5-requerimientos-no-funcionales)
6. [Casos de uso](#6-casos-de-uso)
7. [Matriz de trazabilidad](#7-matriz-de-trazabilidad)

---

## 1. Propósito y alcance

**Problema.** Un refugio de animales lleva en papel o en hojas sueltas qué mascotas tiene, quién quiere adoptarlas, qué solicitudes aprobó, las vacunas de cada animal y las visitas que hace después de una adopción. La información se pierde y es difícil saber si una mascota ya fue adoptada.

**Solución.** Una aplicación web, hecha con microservicios, donde el personal del refugio:

- registra las mascotas y los adoptantes;
- registra solicitudes de adopción con **una o varias mascotas a la vez**, como un carrito, y las aprueba o rechaza;
- lleva el historial veterinario de cada mascota;
- hace el seguimiento post-adopción con sus visitas.

**Dentro del alcance:** los 5 módulos anteriores, su API REST, la interfaz web y la tolerancia a fallos entre servicios.

**Fuera del alcance:** inicio de sesión y roles, pagos, subida de archivos (la foto es solo un enlace, `fotoUrl`), notificaciones por correo y despliegue en la nube.

---

## 2. Actores

| Actor | Descripción |
|---|---|
| **Personal del refugio** | Único usuario de la aplicación web. Registra mascotas, adoptantes y solicitudes; aprueba o rechaza; registra controles y visitas. No hay login: el sistema está pensado para la computadora del refugio. |
| **Adoptante** | Persona que quiere adoptar. No usa el sistema directamente: el personal registra sus datos y su solicitud. |
| **Veterinario** | Atiende a las mascotas. El personal registra sus controles; su nombre queda en cada control. |
| **Sistema (microservicios)** | Actor secundario: los servicios se consultan entre sí por Feign para validar datos (por ejemplo, adopción consulta a mascota). |

---

## 3. Requerimientos funcionales

Prioridad: **Alta** = sin esto el sistema no cumple su propósito; **Media** = necesario para el proceso completo; **Baja** = apoyo.

### 3.1 Mascotas (`ms-mascota-service`)

| ID | Requerimiento | Prioridad |
|---|---|---|
| RF-01 | Registrar una mascota con nombre, especie, raza, edad, sexo y enlace a su foto. Toda mascota nueva queda `DISPONIBLE`. | Alta |
| RF-02 | Listar las mascotas con su foto y su estado, buscar una por su ID y filtrar la lista por nombre, especie, raza o estado. | Alta |
| RF-03 | Editar los datos de una mascota sin perder su estado. | Media |
| RF-04 | Eliminar una mascota. | Baja |
| RF-05 | Cambiar el estado de **varias mascotas en una sola operación** (todas o ninguna). Lo usa el servicio de adopción al aprobar. | Alta |

### 3.2 Adoptantes (`ms-adoptante-service`)

| ID | Requerimiento | Prioridad |
|---|---|---|
| RF-06 | Registrar un adoptante con DNI, nombres, apellidos, teléfono, correo y dirección. | Alta |
| RF-07 | Listar, buscar (por ID, DNI, nombre, teléfono o correo), editar y eliminar adoptantes, y consultar las solicitudes de un adoptante con las mascotas que adoptó. | Media |

### 3.3 Solicitudes de adopción (`ms-adopcion-service`)

| ID | Requerimiento | Prioridad |
|---|---|---|
| RF-08 | Registrar una solicitud de adopción para un adoptante con **una o varias mascotas** (adopción múltiple). La solicitud queda `PENDIENTE` con la fecha del día. | Alta |
| RF-09 | Listar las solicitudes mostrando el nombre de cada mascota y del adoptante, obtenidos de sus servicios, y filtrarlas por estado (`PENDIENTE`, `APROBADA`, `RECHAZADA`) o por texto. | Alta |
| RF-10 | Aprobar una solicitud pendiente: la solicitud pasa a `APROBADA` y **todas** sus mascotas a `ADOPTADA`. | Alta |
| RF-11 | Rechazar una solicitud pendiente con un motivo opcional: pasa a `RECHAZADA` y sus mascotas siguen `DISPONIBLE`. | Alta |
| RF-12 | Eliminar una solicitud junto con su detalle de mascotas. | Baja |

### 3.4 Veterinaria (`ms-veterinaria-service`)

| ID | Requerimiento | Prioridad |
|---|---|---|
| RF-13 | Registrar un control veterinario de una mascota: fecha, tipo (`VACUNA`, `DESPARASITACION`, `CONSULTA`, `ESTERILIZACION`), descripción y veterinario. | Media |
| RF-14 | Consultar el historial de controles de una mascota y la lista general (filtrable por texto y tipo); editar y eliminar controles. | Media |

### 3.5 Seguimiento post-adopción (`ms-seguimiento-service`)

| ID | Requerimiento | Prioridad |
|---|---|---|
| RF-15 | Iniciar el seguimiento de una adopción aprobada. | Media |
| RF-16 | Registrar visitas al seguimiento: fecha, estado de la mascota (`BUENO`, `REGULAR`, `PREOCUPANTE`) y nota. | Media |
| RF-17 | Listar los seguimientos con sus visitas (filtrables por texto y por el estado de la última visita), buscar el de una adopción y eliminarlo. | Baja |

---

## 4. Reglas de negocio

| ID | Regla | Dónde se valida | Respuesta si no se cumple |
|---|---|---|---|
| RN-01 | Una mascota nueva siempre entra `DISPONIBLE`; al editarla sin estado, conserva el que tenía. | ms-mascota | — |
| RN-02 | El DNI de un adoptante no se puede repetir. | ms-adoptante (columna `unique`) | 409 |
| RN-03 | Una solicitud debe tener un adoptante existente y **al menos una** mascota. | ms-adopcion | 400 |
| RN-04 | Cada mascota de la solicitud debe existir, estar `DISPONIBLE` y no repetirse dentro de la misma solicitud. | ms-adopcion (Feign a mascota) | 400 |
| RN-05 | Solo se aprueba o rechaza una solicitud `PENDIENTE`, y una sola vez. | ms-adopcion | 400 |
| RN-06 | Al aprobar, **todas** las mascotas pasan a `ADOPTADA` o **ninguna**. Si alguna ya fue adoptada por otra solicitud, no se aprueba. | ms-mascota (`@Transactional`) y ms-adopcion | 400 |
| RN-07 | Si después de marcar las mascotas no se puede guardar la solicitud `APROBADA`, las mascotas vuelven a `DISPONIBLE` (compensación, patrón Saga). | ms-adopcion | 500 |
| RN-08 | Rechazar no cambia el estado de las mascotas. | ms-adopcion | — |
| RN-09 | Un control veterinario solo se registra para una mascota existente. | ms-veterinaria (Feign a mascota) | 400 |
| RN-10 | Solo una adopción `APROBADA` puede tener seguimiento, y como máximo uno. | ms-seguimiento (Feign a adopción) | 400 / 409 |
| RN-11 | Si el servicio que se necesita consultar está caído, la operación de escritura no se hace a medias. | Cada servicio que usa Feign | 503 |

---

## 5. Requerimientos no funcionales

| ID | Categoría | Requerimiento | Cómo se cumple |
|---|---|---|---|
| RNF-01 | Arquitectura | El sistema se divide en microservicios independientes, uno por módulo del negocio. | 5 servicios Spring Boot, cada uno con su proyecto Maven. |
| RNF-02 | Datos | Cada microservicio tiene su propia base de datos; se usan al menos 3 bases distintas. | 5 bases en 3 motores: PostgreSQL (2), MySQL (2) y MongoDB (1). Sin claves foráneas entre bases. |
| RNF-03 | Configuración | La configuración está centralizada y fuera del código. | Config Server (7070) lee `config-data/` desde GitHub. |
| RNF-04 | Descubrimiento | Los servicios se encuentran por nombre, no por dirección fija. | Eureka (8761); Feign y Gateway usan el `spring.application.name`. |
| RNF-05 | Punto de entrada | El cliente web usa una sola dirección para todo el backend. | Gateway (8080) con rutas `lb://`; Angular solo conoce `http://localhost:8080`. |
| RNF-06 | Tolerancia a fallos | Si un servicio cae, los demás siguen funcionando y el usuario recibe un mensaje claro. | Resilience4j: Circuit Breaker con fallback, ventana de 10 llamadas, umbral del 50 %, 10 s abierto. |
| RNF-07 | Rendimiento | Ninguna llamada entre servicios espera más de 3 segundos. | `timeout-duration: 3s` en Resilience4j. |
| RNF-08 | Escalabilidad | Un servicio puede tener varias instancias y la carga se reparte. | LoadBalancer; ms-mascota se lanza con `PORT=0` para tener instancias extra. |
| RNF-09 | Consistencia | Una operación que cambia datos en dos servicios no deja datos a medias. | Transacción local con `@Transactional` y patrón Saga con compensación (RN-06, RN-07). |
| RNF-10 | Portabilidad | Las bases se levantan igual en cualquier computadora. | `docker-compose.yml` con un contenedor por base. |
| RNF-11 | Seguridad | Solo la web autorizada puede llamar a la API desde el navegador. | CORS solo en el Gateway, con `allowedOrigins: http://localhost:4200`. El Config Server usa Basic Auth. |
| RNF-12 | Interoperabilidad | La comunicación usa HTTP/REST con JSON. | Controllers `@RestController` y clientes OpenFeign. |
| RNF-13 | Documentación | La API está documentada y se puede probar sin la web. | Swagger en `/doc/swagger-ui.html` de cada servicio; colección de Postman con 50 peticiones y 77 pruebas. |
| RNF-14 | Mantenibilidad | El código de todos los servicios sigue la misma estructura y la lógica principal tiene pruebas automáticas. | Capas controller → service → repository → entity, más dto y feign; Lombok. 24 pruebas unitarias con JUnit 5 y Mockito (adopción, mascota, validación de adoptante). |
| RNF-15 | Usabilidad e integridad de datos | El usuario ve si una operación funcionó o por qué falló, y no se guardan datos inválidos aunque se llame a la API sin la web. | Validación en Angular (`Validators`) y en el backend (Bean Validation con `@Valid`, 400 con mensaje); avisos verdes y rojos; el `errorInterceptor` muestra el `message`. Filtros de búsqueda en cada lista. |

---

## 6. Casos de uso

### 6.1 Diagrama de casos de uso

Mermaid no tiene diagrama de casos de uso, así que se dibuja con un diagrama de flujo: el actor a la izquierda y los casos de uso agrupados por microservicio.

```mermaid
flowchart LR
    P(["👤 Personal del refugio"])

    subgraph SIS["Sistema Huellitas"]
        subgraph M["ms-mascota"]
            CU01(["CU-01 Gestionar mascotas"])
        end
        subgraph A["ms-adoptante"]
            CU02(["CU-02 Gestionar adoptantes"])
        end
        subgraph AD["ms-adopcion"]
            CU03(["CU-03 Registrar solicitud<br/>con varias mascotas"])
            CU04(["CU-04 Aprobar solicitud"])
            CU05(["CU-05 Rechazar solicitud"])
            VAL(["Validar mascotas<br/>y adoptante"])
            MAR(["Marcar mascotas<br/>ADOPTADAS en lote"])
        end
        subgraph V["ms-veterinaria"]
            CU06(["CU-06 Registrar control veterinario"])
        end
        subgraph S["ms-seguimiento"]
            CU07(["CU-07 Iniciar seguimiento"])
            CU08(["CU-08 Registrar visita"])
        end
    end

    P --- CU01 & CU02 & CU03 & CU04 & CU05 & CU06 & CU07 & CU08
    CU03 -. "«include»" .-> VAL
    CU04 -. "«include»" .-> MAR
    CU08 -. "«extend» (requiere CU-07)" .-> CU07
```

### 6.2 CU-03 Registrar solicitud con varias mascotas

| Campo | Contenido |
|---|---|
| Actor | Personal del refugio |
| Requerimientos | RF-08, RN-03, RN-04 |
| Precondición | Existen el adoptante y al menos una mascota `DISPONIBLE`. |
| Postcondición | Hay una solicitud `PENDIENTE` con una fila de detalle por cada mascota elegida. |

**Flujo básico**

1. El usuario abre **Solicitudes** y elige al adoptante.
2. Elige una mascota disponible y pulsa **Agregar a la solicitud**. La mascota aparece en la lista y desaparece del selector.
3. Repite el paso 2 con cada mascota que quiera agregar. Puede quitar una con **Quitar**.
4. Escribe una observación (opcional) y pulsa **Registrar solicitud**.
5. Angular envía un solo `POST /adopcion` con el adoptante y la lista de mascotas.
6. ms-adopcion consulta por Feign al adoptante y a cada mascota.
7. ms-adopcion guarda la cabecera y todos los detalles en una sola transacción.
8. La web muestra "Solicitud registrada como PENDIENTE con N mascota(s)".

**Flujos alternativos**

- **3a. No agregó ninguna mascota:** la web no envía la solicitud y muestra "Seleccione el adoptante y agregue al menos una mascota".
- **6a. Una mascota no existe, no está disponible o está repetida:** responde 400 con el motivo y no se guarda nada.
- **6b. ms-mascota o ms-adoptante está caído:** el Circuit Breaker devuelve el fallback; responde 503 y no se guarda nada.

### 6.3 CU-04 Aprobar solicitud

| Campo | Contenido |
|---|---|
| Actor | Personal del refugio |
| Requerimientos | RF-10, RN-05, RN-06, RN-07, RN-11 |
| Precondición | La solicitud está `PENDIENTE`. |
| Postcondición | La solicitud está `APROBADA` y todas sus mascotas `ADOPTADA`. |

**Flujo básico**

1. El usuario pulsa **Aprobar** en una solicitud pendiente y confirma.
2. ms-adopcion comprueba que la solicitud siga `PENDIENTE`.
3. ms-adopcion consulta cada mascota por Feign para confirmar que sigue `DISPONIBLE`.
4. ms-adopcion llama una sola vez a `PUT /mascota/estado` con todos los IDs. ms-mascota las cambia a `ADOPTADA` en una sola transacción.
5. ms-adopcion guarda la solicitud como `APROBADA`.
6. La web muestra "Solicitud APROBADA: N mascota(s) quedaron ADOPTADAS".

**Flujos alternativos**

- **2a. La solicitud ya fue aprobada o rechazada:** 400 "La solicitud ya fue …".
- **3a. Otra solicitud ya se llevó alguna de las mascotas:** 400 "La mascota X ya no está disponible". No cambia nada.
- **4a. ms-mascota está caído:** el fallback devuelve una lista vacía; 503 y la solicitud sigue `PENDIENTE`.
- **5a. Falla el guardado de la solicitud:** compensación. ms-adopcion vuelve a llamar a `PUT /mascota/estado` con `DISPONIBLE` y responde 500.

### 6.4 CU-07 Iniciar seguimiento

| Campo | Contenido |
|---|---|
| Actor | Personal del refugio |
| Requerimientos | RF-15, RN-10 |
| Precondición | La adopción está `APROBADA` y no tiene seguimiento. |
| Postcondición | Existe un documento en MongoDB con la adopción y una lista de visitas vacía. |

**Flujo básico**

1. El usuario abre **Seguimiento**, elige una adopción aprobada y pulsa **Iniciar seguimiento**.
2. ms-seguimiento consulta la adopción por Feign; la respuesta ya trae las mascotas y el adoptante.
3. Comprueba que no exista otro seguimiento para esa adopción.
4. Guarda el documento y la web muestra "Seguimiento iniciado".

**Flujos alternativos**

- **2a. La adopción no está aprobada:** 400.
- **2b. ms-adopcion está caído:** 503.
- **3a. Ya tiene seguimiento:** 409.

---

## 7. Matriz de trazabilidad

| Requerimiento | Microservicio | Endpoint | Pantalla | Prueba en Postman |
|---|---|---|---|---|
| RF-01 | mascota | `POST /mascota` | Mascotas | Crear mascota |
| RF-02 | mascota | `GET /mascota`, `GET /mascota/{id}` | Mascotas (buscador y filtro de estado) | Listar mascotas, Buscar mascota, Buscar mascota inexistente (404) |
| RF-03 | mascota | `PUT /mascota/{id}` | Mascotas | Actualizar mascota (sin estado: lo conserva) |
| RF-04 | mascota | `DELETE /mascota/{id}` | Mascotas | Eliminar mascota |
| RF-05 | mascota | `PUT /mascota/estado` | — (lo usa adopción) | Lote en mascota con una ya ADOPTADA (400) |
| RF-06 | adoptante | `POST /adoptante` | Adoptantes | Crear adoptante, DNI repetido (409), DNI inválido (400) |
| RF-07 | adoptante, adopcion | `GET`, `PUT`, `DELETE /adoptante/{id}`, `GET /adopcion/adoptante/{id}` | Adoptantes (buscador y botón Solicitudes) | Listar y Buscar adoptante, Solicitudes del adoptante |
| RF-08 | adopcion | `POST /adopcion` | Solicitudes | Crear solicitud con 2 mascotas, mascota repetida (400), sin mascotas (400) |
| RF-09 | adopcion | `GET /adopcion` | Solicitudes (botones por estado) | Listar solicitudes (con mascotas y adoptante) |
| RF-10 | adopcion → mascota | `PUT /adopcion/{id}/aprobar` | Solicitudes | Aprobar solicitud, Ver mascota 3: también ADOPTADA |
| RF-11 | adopcion | `PUT /adopcion/{id}/rechazar` | Solicitudes | Rechazar solicitud 2 |
| RF-12 | adopcion | `DELETE /adopcion/{id}` | Solicitudes | Eliminar solicitud |
| RF-13 | veterinaria → mascota | `POST /veterinaria` | Veterinaria | Registrar control, Control de mascota inexistente (400), Control sin tipo y con fecha futura (400) |
| RF-14 | veterinaria | `GET /veterinaria/mascota/{id}` | Veterinaria | Historial de la mascota |
| RF-15 | seguimiento → adopcion | `POST /seguimiento` | Seguimiento | Iniciar seguimiento, repetido (409), de solicitud RECHAZADA (400) |
| RF-16 | seguimiento | `POST /seguimiento/{id}/visita` | Seguimiento | Agregar visita 1 y 2 |
| RF-17 | seguimiento | `GET /seguimiento`, `GET /seguimiento/adopcion/{id}` | Seguimiento | Listar seguimientos, Buscar seguimiento por adopción |
