package com.ejemplo.msseguimiento.dto;

import lombok.Data;
import java.time.LocalDate;
import java.util.List;

// Copia de lo que devuelve GET /adopcion/{id}. ms-adopcion ya trae las mascotas y el adoptante
// completos, así que este servicio solo necesita UN cliente Feign (hacia adopción).
// Una adopción puede tener varias mascotas: van en "detalles".
@Data
public class Adopcion {
    private Integer id;
    private Integer adoptanteId;
    private LocalDate fecha;
    private String estado;        // PENDIENTE / APROBADA / RECHAZADA
    private String observacion;
    private List<DetalleAdopcion> detalles;
    private Adoptante adoptante;
}
