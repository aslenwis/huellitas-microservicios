package com.ejemplo.msseguimiento.controller;

import com.ejemplo.msseguimiento.entity.Seguimiento;
import com.ejemplo.msseguimiento.entity.Visita;
import com.ejemplo.msseguimiento.service.SeguimientoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/seguimiento")
@RequiredArgsConstructor
public class SeguimientoController {

    private final SeguimientoService seguimientoService;

    @GetMapping
    public ResponseEntity<List<Seguimiento>> listar() {
        return ResponseEntity.ok(seguimientoService.listar());
    }

    // El id es un String (ObjectId de MongoDB), p. ej. 6760a1f2c3...
    @GetMapping("/{id}")
    public ResponseEntity<Seguimiento> buscar(@PathVariable String id) {
        return seguimientoService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/adopcion/{adopcionId}")
    public ResponseEntity<Seguimiento> buscarPorAdopcion(@PathVariable Integer adopcionId) {
        return seguimientoService.buscarPorAdopcion(adopcionId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Body: { "adopcionId": 1 }
    @PostMapping
    public ResponseEntity<Seguimiento> crear(@Valid @RequestBody Seguimiento seguimiento) {
        return ResponseEntity.ok(seguimientoService.crear(seguimiento.getAdopcionId()));
    }

    // Body: { "fecha": "2026-12-20", "estado": "BUENO", "nota": "..." }
    @PostMapping("/{id}/visita")
    public ResponseEntity<Seguimiento> agregarVisita(@PathVariable String id,
                                                     @Valid @RequestBody Visita visita) {
        return seguimientoService.agregarVisita(id, visita)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable String id) {
        seguimientoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
