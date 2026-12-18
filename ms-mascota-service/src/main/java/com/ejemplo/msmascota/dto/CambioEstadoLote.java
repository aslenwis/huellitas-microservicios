package com.ejemplo.msmascota.dto;

import com.ejemplo.msmascota.entity.EstadoMascota;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;

// Cuerpo de PUT /mascota/estado: varias mascotas y el estado que deben tomar.
// Lo envía ms-adopcion al aprobar una solicitud con varias mascotas (el "carrito").
// Ejemplo: { "ids": [1, 4, 7], "estado": "ADOPTADA" }
@Data
public class CambioEstadoLote {
    @NotEmpty(message = "Indique al menos una mascota (ids)")
    private List<Integer> ids;

    @NotNull(message = "El estado es obligatorio (DISPONIBLE o ADOPTADA)")
    private EstadoMascota estado;
}
