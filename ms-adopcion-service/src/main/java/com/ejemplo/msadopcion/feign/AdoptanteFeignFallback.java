package com.ejemplo.msadopcion.feign;

import com.ejemplo.msadopcion.dto.Adoptante;
import org.springframework.stereotype.Component;

// Respuesta cuando ms-adoptante-service no responde o el circuito está abierto
@Component
public class AdoptanteFeignFallback implements AdoptanteFeign {

    public static final String NO_DISPONIBLE = "Servicio no disponible";

    @Override
    public Adoptante buscarPorId(Integer id) {
        Adoptante adoptante = new Adoptante();
        adoptante.setId(id);
        adoptante.setNombres(NO_DISPONIBLE);
        return adoptante;
    }
}
