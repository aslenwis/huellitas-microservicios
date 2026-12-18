package com.ejemplo.msadoptante.controller;

import com.ejemplo.msadoptante.entity.Adoptante;
import com.ejemplo.msadoptante.service.AdoptanteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/adoptante")
@RequiredArgsConstructor
public class AdoptanteController {

    private final AdoptanteService adoptanteService;

    @GetMapping
    public ResponseEntity<List<Adoptante>> listar() {
        return ResponseEntity.ok(adoptanteService.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Adoptante> buscar(@PathVariable Integer id) {
        return adoptanteService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Adoptante> guardar(@Valid @RequestBody Adoptante adoptante) {
        // DNI repetido: 409 Conflict en vez del 500 que daría la restricción unique de la BD
        if (adoptanteService.existeDni(adoptante.getDni())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
        return ResponseEntity.ok(adoptanteService.guardar(adoptante));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Adoptante> actualizar(@PathVariable Integer id,
                                                @Valid @RequestBody Adoptante adoptante) {
        return adoptanteService.actualizar(id, adoptante)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        adoptanteService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
