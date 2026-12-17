package com.ejemplo.msseguimiento.dto;

import lombok.Data;

// Una mascota de la adopción (copia del detalle que devuelve ms-adopcion)
@Data
public class DetalleAdopcion {
    private Integer mascotaId;
    private Mascota mascota;
}
