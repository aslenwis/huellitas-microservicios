package com.ejemplo.msmascota.service;

import com.ejemplo.msmascota.entity.EstadoMascota;
import com.ejemplo.msmascota.entity.Mascota;
import java.util.List;
import java.util.Optional;

public interface MascotaService {
    List<Mascota> listar();
    Optional<Mascota> buscarPorId(Integer id);
    Mascota guardar(Mascota mascota);
    Optional<Mascota> actualizar(Integer id, Mascota mascota);
    // Lo usará ms-adopcion por Feign al aprobar una solicitud
    Optional<Mascota> cambiarEstado(Integer id, EstadoMascota estado);
    void eliminar(Integer id);
}
