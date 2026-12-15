package com.ejemplo.msseguimiento.feign;

import com.ejemplo.msseguimiento.dto.Adopcion;
import org.springframework.stereotype.Component;

// Respuesta cuando ms-adopcion-service no responde o el circuito está abierto
@Component
public class AdopcionFeignFallback implements AdopcionFeign {

    public static final String NO_DISPONIBLE = "Servicio no disponible";

    @Override
    public Adopcion buscarPorId(Integer id) {
        Adopcion adopcion = new Adopcion();
        adopcion.setId(id);
        adopcion.setEstado(NO_DISPONIBLE);
        return adopcion;
    }
}
