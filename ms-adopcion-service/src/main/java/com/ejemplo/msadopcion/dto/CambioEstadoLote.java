package com.ejemplo.msadopcion.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

// Lo que se envía a PUT /mascota/estado: varias mascotas y el estado que deben tomar.
// Ejemplo: { "ids": [1, 4, 7], "estado": "ADOPTADA" }
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CambioEstadoLote {
    private List<Integer> ids;
    private String estado;   // DISPONIBLE / ADOPTADA (como texto, igual que en Mascota)
}
