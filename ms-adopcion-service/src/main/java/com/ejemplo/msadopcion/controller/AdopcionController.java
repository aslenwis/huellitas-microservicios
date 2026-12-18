package com.ejemplo.msadopcion.controller;

import com.ejemplo.msadopcion.entity.Adopcion;
import com.ejemplo.msadopcion.service.AdopcionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/adopcion")
@RequiredArgsConstructor
public class AdopcionController {

    private final AdopcionService adopcionService;

    @GetMapping
    public ResponseEntity<List<Adopcion>> listar() {
        return ResponseEntity.ok(adopcionService.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Adopcion> buscar(@PathVariable Integer id) {
        return adopcionService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Solicitudes de un adoptante: GET /adopcion/adoptante/3
    // Vive aquí y no en ms-adoptante porque la relación adoptante-mascota solo existe en ms_adopcion
    // (y que adoptante llame a adopción formaría un ciclo de Feign).
    @GetMapping("/adoptante/{adoptanteId}")
    public ResponseEntity<List<Adopcion>> listarPorAdoptante(@PathVariable Integer adoptanteId) {
        return ResponseEntity.ok(adopcionService.listarPorAdoptante(adoptanteId));
    }

    // Body (una o varias mascotas, como un carrito):
    // { "adoptanteId": 1, "observacion": "...", "detalles": [ {"mascotaId": 1}, {"mascotaId": 4} ] }
    @PostMapping
    public ResponseEntity<Adopcion> crear(@Valid @RequestBody Adopcion adopcion) {
        return ResponseEntity.ok(adopcionService.crear(adopcion));
    }

    // No hay PUT general: la solicitud solo cambia con aprobar o rechazar
    @PutMapping("/{id}/aprobar")
    public ResponseEntity<Adopcion> aprobar(@PathVariable Integer id) {
        return ResponseEntity.ok(adopcionService.aprobar(id));
    }

    @PutMapping("/{id}/rechazar")
    public ResponseEntity<Adopcion> rechazar(@PathVariable Integer id,
                                             @RequestParam(required = false) String observacion) {
        return ResponseEntity.ok(adopcionService.rechazar(id, observacion));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        adopcionService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
