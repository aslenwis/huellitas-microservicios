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
    // Cambio de una sola mascota (uso manual desde Swagger o Postman)
    Optional<Mascota> cambiarEstado(Integer id, EstadoMascota estado);
    // Adopción múltiple: cambia varias mascotas a la vez, todas o ninguna (una sola transacción)
    List<Mascota> cambiarEstadoLote(List<Integer> ids, EstadoMascota estado);
    void eliminar(Integer id);
}
