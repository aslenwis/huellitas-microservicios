package com.ejemplo.msveterinaria.feign;

import com.ejemplo.msveterinaria.dto.Mascota;
import org.springframework.stereotype.Component;

// Respuesta cuando ms-mascota-service no responde o el circuito está abierto
@Component
public class MascotaFeignFallback implements MascotaFeign {

    public static final String NO_DISPONIBLE = "Servicio no disponible";

    @Override
    public Mascota buscarPorId(Integer id) {
        Mascota mascota = new Mascota();
        mascota.setId(id);
        mascota.setNombre(NO_DISPONIBLE);
        return mascota;
    }
}
