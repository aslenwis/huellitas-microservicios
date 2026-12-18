package com.ejemplo.msadopcion.entity;

import com.ejemplo.msadopcion.dto.Mascota;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Transient;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

// DETALLE de la solicitud: cada mascota del "carrito" es una fila.
// Tabla detalle_adopcion: id, mascota_id, adopcion_id (la pone la cabecera con @JoinColumn).
@Entity
@Data
public class DetalleAdopcion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Integer id;

    // Solo el ID: la mascota vive en otra base (ms_mascota)
    @NotNull(message = "Falta mascotaId en un detalle")
    private Integer mascotaId;

    // No es columna: se llena con Feign al consultar
    @Transient
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Mascota mascota;
}
