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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.time.LocalDate;

// Un control veterinario (vacuna, desparasitación, consulta...) de una mascota.
// Las reglas de jakarta.validation se revisan con @Valid en el controller (400 si no cumplen).
@Entity
@Data
public class Control {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Integer id;

    // Referencia a ms-mascota-service: solo el ID (que exista lo valida el servicio por Feign)
    @NotNull(message = "La mascota es obligatoria (mascotaId)")
    private Integer mascotaId;

    @PastOrPresent(message = "La fecha del control no puede ser futura")
    private LocalDate fecha;          // si no se envía, se usa la fecha de hoy

    @NotNull(message = "El tipo es obligatorio (VACUNA, DESPARASITACION, CONSULTA o ESTERILIZACION)")
    @Enumerated(EnumType.STRING)
    private TipoControl tipo;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 255, message = "La descripción admite como máximo 255 caracteres")
    private String descripcion;       // p. ej. "Vacuna antirrábica, 1.ª dosis"

    @NotBlank(message = "El veterinario es obligatorio")
    @Size(max = 80, message = "El nombre del veterinario admite como máximo 80 caracteres")
    private String veterinario;       // nombre del veterinario que atendió

    // No es columna: se llena con Feign al consultar
    @Transient
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Mascota mascota;
}
