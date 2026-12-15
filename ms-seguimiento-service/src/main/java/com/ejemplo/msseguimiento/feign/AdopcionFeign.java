package com.ejemplo.msseguimiento.feign;

import com.ejemplo.msseguimiento.dto.Adopcion;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// dismiss404 = true: adopción inexistente -> null (no se confunde con el fallback de servicio caído)
@FeignClient(name = "ms-adopcion-service", path = "/adopcion",
        fallback = AdopcionFeignFallback.class, dismiss404 = true)
public interface AdopcionFeign {

    @GetMapping("/{id}")
    Adopcion buscarPorId(@PathVariable("id") Integer id);
}
