package com.ejemplo.msseguimiento.service;

import com.ejemplo.msseguimiento.entity.Seguimiento;
import com.ejemplo.msseguimiento.entity.Visita;
import java.util.List;
import java.util.Optional;

public interface SeguimientoService {
    List<Seguimiento> listar();
    Optional<Seguimiento> buscarPorId(String id);
    Optional<Seguimiento> buscarPorAdopcion(Integer adopcionId);
    Seguimiento crear(Integer adopcionId);
    Optional<Seguimiento> agregarVisita(String id, Visita visita);
    void eliminar(String id);
}
