package com.ejemplo.msveterinaria.controller;

import com.ejemplo.msveterinaria.entity.Control;
import com.ejemplo.msveterinaria.service.ControlService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

// Ruta /veterinaria (la del Gateway); cada registro es un Control
@RestController
@RequestMapping("/veterinaria")
@RequiredArgsConstructor
public class ControlController {

    private final ControlService controlService;

    @GetMapping
    public ResponseEntity<List<Control>> listar() {
        return ResponseEntity.ok(controlService.listar());
    }

    // Historial veterinario de una mascota
    @GetMapping("/mascota/{mascotaId}")
    public ResponseEntity<List<Control>> listarPorMascota(@PathVariable Integer mascotaId) {
        return ResponseEntity.ok(controlService.listarPorMascota(mascotaId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Control> buscar(@PathVariable Integer id) {
        return controlService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Control> guardar(@Valid @RequestBody Control control) {
        return ResponseEntity.ok(controlService.guardar(control));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Control> actualizar(@PathVariable Integer id,
                                              @Valid @RequestBody Control control) {
        return controlService.actualizar(id, control)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        controlService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
