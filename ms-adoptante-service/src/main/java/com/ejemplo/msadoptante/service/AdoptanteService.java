package com.ejemplo.msadoptante.service;

import com.ejemplo.msadoptante.entity.Adoptante;
import java.util.List;
import java.util.Optional;

public interface AdoptanteService {
    List<Adoptante> listar();
    Optional<Adoptante> buscarPorId(Integer id);
    boolean existeDni(String dni);
    Adoptante guardar(Adoptante adoptante);
    Optional<Adoptante> actualizar(Integer id, Adoptante adoptante);
    void eliminar(Integer id);
}
