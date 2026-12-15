package com.ejemplo.msveterinaria.feign;

import com.ejemplo.msveterinaria.dto.Mascota;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// dismiss404 = true: mascota inexistente -> null (no se confunde con el fallback de servicio caído)
@FeignClient(name = "ms-mascota-service", path = "/mascota",
        fallback = MascotaFeignFallback.class, dismiss404 = true)
public interface MascotaFeign {

    @GetMapping("/{id}")
    Mascota buscarPorId(@PathVariable("id") Integer id);
}
