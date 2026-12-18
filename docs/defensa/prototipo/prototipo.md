# Huellitas: prototipo de la interfaz

Prototipo de **baja fidelidad** (wireframes): cajas y textos en gris que muestran **qué hay en cada pantalla y cómo se usa**, no los colores ni el diseño final. Sirve para acordar el funcionamiento antes de programar la interfaz. Cada pantalla corresponde a requerimientos de [requerimientos.md](../requerimientos.md).

- Las imágenes salen de [`prototipo.html`](prototipo.html). Al abrirlo en el navegador se ven todas las pantallas; con `#solicitudes` (o `#mascotas`, `#adoptantes`, `#veterinaria`, `#seguimiento`, `#navegacion`) al final de la dirección se ve una sola.
- La misma versión está en **Figma**: [Huellitas - Prototipo](https://www.figma.com/design/l217iotA6Y2fcq22D2NS0m). Hay un marco por pantalla (P0 a P5) con sus notas al lado, armados con componentes reutilizables (botón, campo, estado, barra). Para mostrarlo en la defensa, selecciona un marco y pulsa *Present*.
- Los círculos numerados se explican debajo de cada imagen.

**Patrón común de todas las pantallas:** arriba la barra de navegación; luego un formulario para registrar o editar; abajo una tabla con los registros y sus acciones, con una barra de **filtros** encima (buscador, selector y contador "N de M"). Los filtros trabajan en el navegador sobre la lista ya cargada: no hacen llamadas extra al backend. Los mensajes del sistema salen como aviso: verde si la operación funcionó y rojo con el motivo si falló (el `message` que envía el backend).

---

## P0. Mapa de navegación

![Mapa de navegación](navegacion.png)

- Cinco pantallas, una por microservicio de negocio. Todas están siempre accesibles desde la barra; la ruta por defecto es **Mascotas**.
- El flujo principal recorre las pantallas en orden: registrar mascotas → registrar adoptante → armar y registrar la solicitud con varias mascotas → aprobar → seguimiento con visitas.
- Veterinaria no depende del flujo: se usa en cualquier momento para una mascota existente.

---

## P1. Mascotas (RF-01 a RF-04)

![Pantalla Mascotas](mascotas.png)

1. **Barra de navegación.** La pestaña activa va subrayada.
2. **Formulario de registro.** Nombre y especie son obligatorios. No hay campo *estado*: toda mascota nueva entra `DISPONIBLE` (RN-01). Al pulsar **Editar** en la tabla, el mismo formulario se llena con los datos y el título cambia de "Nueva mascota" a "Editar mascota".
3. **Foto como enlace.** Se pega la dirección de una imagen; no se sube ningún archivo (fuera del alcance).
4. **Estado.** `DISPONIBLE` o `ADOPTADA`. Cambia solo cuando se aprueba una solicitud, no a mano.
5. **Acciones por fila:** Editar y Eliminar (con confirmación). Al pulsar Editar, la página sube al formulario.
6. **Filtros.** Buscador por ID (un número busca el ID exacto), nombre, especie o raza, y selector de estado. **Limpiar** quita los filtros; el contador indica cuántas mascotas se ven del total.

---

## P2. Adoptantes (RF-06, RF-07)

![Pantalla Adoptantes](adoptantes.png)

1. **DNI de 8 dígitos**, obligatorio y único (RN-02).
2. **Aviso de error.** Si el DNI ya existe, el backend responde 409 y la web muestra el aviso rojo. Así se ve cualquier error de negocio en todo el sistema.
3. **Buscador** por ID, DNI, nombre, teléfono o correo.
4. **Solicitudes.** Consulta `GET /adopcion/adoptante/{id}`: las solicitudes de esa persona. Está en ms-adopcion porque ahí se guarda la relación adoptante–mascota.
5. **Solicitudes del adoptante.** Lista sus solicitudes y resume las mascotas que ya adoptó (las de solicitudes `APROBADA`).

---

## P3. Solicitudes: adopción múltiple (RF-08 a RF-12)

![Pantalla Solicitudes](solicitudes.png)

Es la pantalla central del sistema y la que implementa la **transacción múltiple**, como un carrito de compras.

1. **Adoptante.** Se elige de los adoptantes registrados.
2. **Mascota.** El selector solo ofrece mascotas `DISPONIBLE` que todavía no están en la solicitud. **Agregar a la solicitud** la pasa a la lista de abajo.
3. **Mascotas en la solicitud (el carrito).** Se pueden agregar varias y quitar cualquiera antes de enviar. Hasta aquí no se ha enviado nada al backend.
4. **Registrar solicitud.** Envía todo en **un solo** `POST /adopcion`. El backend valida cada mascota y guarda la solicitud completa, o no guarda nada (RN-03, RN-04). La solicitud queda `PENDIENTE`.
5. **Acciones según el estado.** Aprobar y Rechazar solo aparecen si está `PENDIENTE` (RN-05). La columna *Mascotas* muestra todas las de la solicitud: "Firulais y Michi".
6. **Confirmación al aprobar.** Avisa que **todas** las mascotas quedarán `ADOPTADA`. Si alguna ya no está disponible, no se aprueba ninguna (RN-06).
7. **Filtro por estado.** Botones TODAS, PENDIENTE, APROBADA y RECHAZADA con la cantidad de cada una, más un buscador por ID, mascota o adoptante.

---

## P4. Veterinaria (RF-13, RF-14)

![Pantalla Veterinaria](veterinaria.png)

1. **Mascota.** Cualquier mascota registrada, esté disponible o adoptada; el backend comprueba por Feign que exista (RN-09).
2. **Tipo de control:** `VACUNA`, `DESPARASITACION`, `CONSULTA` o `ESTERILIZACION`.
3. **Nombre de la mascota** en la tabla: ms-veterinaria solo guarda el `mascotaId` y obtiene el nombre por Feign al listar.
4. **Filtros.** Buscador por ID, mascota, descripción o veterinario, y selector de tipo de control. La fecha del formulario no acepta días futuros.

---

## P5. Seguimiento (RF-15 a RF-17)

![Pantalla Seguimiento](seguimiento.png)

1. **Adopción aprobada.** Solo se ofrecen las adopciones `APROBADA` que aún no tienen seguimiento (RN-10). Se muestran todas sus mascotas.
2. **Nueva visita.** Aparece al pulsar **Agregar visita** en un seguimiento.
3. **Un bloque por seguimiento** (un documento de MongoDB) con su tabla de visitas. Las visitas viven dentro del mismo documento.
4. **Filtros.** Buscador por mascota, adoptante o número de adopción, y selector por el estado de la última visita (`BUENO`, `REGULAR`, `PREOCUPANTE` o sin visitas).

---

## Del prototipo a la aplicación

La aplicación Angular (`huellitas-frontend`) implementa estas pantallas con el mismo orden de elementos. Las diferencias son solo visuales (colores, estilos de los estados y avisos). Los formularios validan lo mismo que el backend (Bean Validation): si un dato no cumple, al pulsar Guardar aparece un mensaje con las reglas y no se envía nada; y si llega uno inválido por la API, el backend responde 400 con el motivo. Para la defensa, el docente evalúa la funcionalidad: lo que muestra cada boceto es lo que hay que explicar en la demostración.
