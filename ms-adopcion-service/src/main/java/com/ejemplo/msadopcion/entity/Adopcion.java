package com.ejemplo.msadopcion.entity;

import com.ejemplo.msadopcion.dto.Adoptante;
import com.ejemplo.msadopcion.dto.Mascota;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Transient;
import lombok.Data;
import java.time.LocalDate;

// Una solicitud de adopción: qué mascota, qué adoptante, cuándo y en qué estado está.
// READ_ONLY: Swagger no muestra estos campos en el ejemplo del POST (los pone el servicio).
@Entity
@Data
public class Adopcion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Integer id;

    // Referencias a otros microservicios: solo el ID (cada servicio tiene su propia BD, no hay FK)
    private Integer mascotaId;
    private Integer adoptanteId;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDate fecha;

    @Enumerated(EnumType.STRING)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private EstadoAdopcion estado;

    private String observacion;

    // No son columnas: se llenan con Feign al consultar
    @Transient
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Mascota mascota;

    @Transient
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Adoptante adoptante;
}
