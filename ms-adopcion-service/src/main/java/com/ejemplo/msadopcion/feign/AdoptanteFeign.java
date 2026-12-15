package com.ejemplo.msadopcion.feign;

import com.ejemplo.msadopcion.dto.Adoptante;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// Igual que MascotaFeign: null = no existe; fallback = servicio caído
@FeignClient(name = "ms-adoptante-service", path = "/adoptante",
        fallback = AdoptanteFeignFallback.class, dismiss404 = true)
public interface AdoptanteFeign {

    @GetMapping("/{id}")
    Adoptante buscarPorId(@PathVariable("id") Integer id);
}
