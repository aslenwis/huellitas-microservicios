package com.ejemplo.msmascota.dto;

import com.ejemplo.msmascota.entity.EstadoMascota;
import lombok.Data;
import java.util.List;

// Cuerpo de PUT /mascota/estado: varias mascotas y el estado que deben tomar.
// Lo envía ms-adopcion al aprobar una solicitud con varias mascotas (el "carrito").
// Ejemplo: { "ids": [1, 4, 7], "estado": "ADOPTADA" }
@Data
public class CambioEstadoLote {
    private List<Integer> ids;
    private EstadoMascota estado;
}
