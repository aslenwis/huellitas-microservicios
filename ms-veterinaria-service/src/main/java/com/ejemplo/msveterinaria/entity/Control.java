package com.ejemplo.msveterinaria.entity;

import com.ejemplo.msveterinaria.dto.Mascota;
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

// Un control veterinario (vacuna, desparasitación, consulta...) de una mascota
@Entity
@Data
public class Control {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Integer id;

    // Referencia a ms-mascota-service: solo el ID
    private Integer mascotaId;

    private LocalDate fecha;          // si no se envía, se usa la fecha de hoy

    @Enumerated(EnumType.STRING)
    private TipoControl tipo;

    private String descripcion;       // p. ej. "Vacuna antirrábica, 1.ª dosis"
    private String veterinario;       // nombre del veterinario que atendió

    // No es columna: se llena con Feign al consultar
    @Transient
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Mascota mascota;
}
