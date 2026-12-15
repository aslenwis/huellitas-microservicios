package com.ejemplo.msadopcion.feign;

import com.ejemplo.msadopcion.dto.Mascota;
import org.springframework.stereotype.Component;

// Respuesta cuando ms-mascota-service no responde o el circuito está abierto
@Component
public class MascotaFeignFallback implements MascotaFeign {

    public static final String NO_DISPONIBLE = "Servicio no disponible";

    @Override
    public Mascota buscarPorId(Integer id) {
        return noDisponible(id);
    }

    @Override
    public Mascota cambiarEstado(Integer id, String estado) {
        return noDisponible(id);
    }

    private Mascota noDisponible(Integer id) {
        Mascota mascota = new Mascota();
        mascota.setId(id);
        mascota.setNombre(NO_DISPONIBLE);
        return mascota;
    }
}
