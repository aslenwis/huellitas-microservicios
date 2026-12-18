package com.ejemplo.msadopcion.service;

import com.ejemplo.msadopcion.entity.Adopcion;
import java.util.List;
import java.util.Optional;

public interface AdopcionService {
    List<Adopcion> listar();
    Optional<Adopcion> buscarPorId(Integer id);
    List<Adopcion> listarPorAdoptante(Integer adoptanteId);
    Adopcion crear(Adopcion adopcion);
    Adopcion aprobar(Integer id);
    Adopcion rechazar(Integer id, String observacion);
    void eliminar(Integer id);
}
