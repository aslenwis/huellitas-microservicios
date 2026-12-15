package com.ejemplo.msseguimiento.entity;

import lombok.Data;
import java.time.LocalDate;

// No es @Document: se guarda DENTRO del documento Seguimiento (lista embebida).
// Por eso no tiene id ni repositorio propio.
@Data
public class Visita {
    private LocalDate fecha;       // si no se envía, se usa la fecha de hoy
    private EstadoVisita estado;
    private String nota;
}
