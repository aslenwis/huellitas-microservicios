package com.ejemplo.msmascota.controller;

import com.ejemplo.msmascota.dto.CambioEstadoLote;
import com.ejemplo.msmascota.entity.EstadoMascota;
import com.ejemplo.msmascota.entity.Mascota;
import com.ejemplo.msmascota.service.MascotaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/mascota")
@RequiredArgsConstructor
public class MascotaController {

    private final MascotaService mascotaService;

    // Para la prueba de LoadBalancer: el log dice qué instancia atendió.
    // Se lee local.server.port (puerto real) porque con PORT=0 server.port vale "0".
    private final Environment environment;

    @GetMapping
    public ResponseEntity<List<Mascota>> listar() {
        return ResponseEntity.ok(mascotaService.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Mascota> buscar(@PathVariable Integer id) {
        log.info("Mascota {} atendida por la instancia del puerto {}", id,
                environment.getProperty("local.server.port"));
        return mascotaService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Mascota> guardar(@Valid @RequestBody Mascota mascota) {
        return ResponseEntity.ok(mascotaService.guardar(mascota));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Mascota> actualizar(@PathVariable Integer id,
                                              @Valid @RequestBody Mascota mascota) {
        return mascotaService.actualizar(id, mascota)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // PUT /mascota/{id}/estado?estado=ADOPTADA  (una sola mascota; uso manual)
    @PutMapping("/{id}/estado")
    public ResponseEntity<Mascota> cambiarEstado(@PathVariable Integer id,
                                                 @RequestParam EstadoMascota estado) {
        return mascotaService.cambiarEstado(id, estado)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // PUT /mascota/estado  body: { "ids": [1, 4], "estado": "ADOPTADA" }
    // Lo llama ms-adopcion al aprobar una adopción múltiple: cambia todas o ninguna.
    @PutMapping("/estado")
    public ResponseEntity<List<Mascota>> cambiarEstadoLote(@Valid @RequestBody CambioEstadoLote cambio) {
        return ResponseEntity.ok(mascotaService.cambiarEstadoLote(cambio.getIds(), cambio.getEstado()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        mascotaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
