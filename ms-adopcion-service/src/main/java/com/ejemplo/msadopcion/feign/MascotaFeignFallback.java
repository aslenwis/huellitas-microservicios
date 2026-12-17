package com.ejemplo.msadopcion.feign;

import com.ejemplo.msadopcion.dto.CambioEstadoLote;
import com.ejemplo.msadopcion.dto.Mascota;
import org.springframework.stereotype.Component;
import java.util.List;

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

    // Lista vacía = no se cambió ninguna mascota (el servicio lo trata como 503)
    @Override
    public List<Mascota> cambiarEstadoLote(CambioEstadoLote cambio) {
        return List.of();
    }
}
