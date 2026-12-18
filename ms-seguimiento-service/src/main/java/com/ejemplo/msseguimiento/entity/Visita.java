package com.ejemplo.msseguimiento.entity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.time.LocalDate;

// No es @Document: se guarda DENTRO del documento Seguimiento (lista embebida).
// Por eso no tiene id ni repositorio propio.
@Data
public class Visita {
    private LocalDate fecha;       // si no se envía, se usa la fecha de hoy
    @NotNull(message = "El estado de la visita es obligatorio (BUENO, REGULAR o PREOCUPANTE)")
    private EstadoVisita estado;

    @NotBlank(message = "La nota de la visita es obligatoria")
    @Size(max = 500, message = "La nota admite como máximo 500 caracteres")
    private String nota;
}
