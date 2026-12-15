package com.ejemplo.msseguimiento.dto;

import lombok.Data;
import java.time.LocalDate;

// Copia de lo que devuelve GET /adopcion/{id}. ms-adopcion ya trae la mascota y el adoptante
// completos, así que este servicio solo necesita UN cliente Feign (hacia adopción).
@Data
public class Adopcion {
    private Integer id;
    private Integer mascotaId;
    private Integer adoptanteId;
    private LocalDate fecha;
    private String estado;        // PENDIENTE / APROBADA / RECHAZADA
    private String observacion;
    private Mascota mascota;
    private Adoptante adoptante;
}
