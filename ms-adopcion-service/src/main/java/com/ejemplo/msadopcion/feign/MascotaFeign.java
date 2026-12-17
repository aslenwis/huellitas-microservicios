package com.ejemplo.msadopcion.feign;

import com.ejemplo.msadopcion.dto.CambioEstadoLote;
import com.ejemplo.msadopcion.dto.Mascota;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.util.List;

// name = spring.application.name de ms-mascota-service (así lo busca en Eureka)
// dismiss404 = true: si la mascota no existe, devuelve null en vez de lanzar error.
//   Así "no existe" (null) no se confunde con "servicio caído" (fallback).
@FeignClient(name = "ms-mascota-service", path = "/mascota",
        fallback = MascotaFeignFallback.class, dismiss404 = true)
public interface MascotaFeign {

    @GetMapping("/{id}")
    Mascota buscarPorId(@PathVariable("id") Integer id);

    // Cambia el estado de varias mascotas en UNA llamada y UNA transacción de ms-mascota
    @PutMapping("/estado")
    List<Mascota> cambiarEstadoLote(@RequestBody CambioEstadoLote cambio);
}
