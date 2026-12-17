package com.ejemplo.msmascota.service.impl;

import com.ejemplo.msmascota.entity.EstadoMascota;
import com.ejemplo.msmascota.entity.Mascota;
import com.ejemplo.msmascota.repository.MascotaRepository;
import com.ejemplo.msmascota.service.MascotaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MascotaServiceImpl implements MascotaService {

    private final MascotaRepository mascotaRepository;

    @Override
    public List<Mascota> listar() {
        return mascotaRepository.findAll();
    }

    @Override
    public Optional<Mascota> buscarPorId(Integer id) {
        return mascotaRepository.findById(id);
    }

    @Override
    public Mascota guardar(Mascota mascota) {
        // Toda mascota nueva entra al refugio como DISPONIBLE
        mascota.setId(null);
        mascota.setEstado(EstadoMascota.DISPONIBLE);
        return mascotaRepository.save(mascota);
    }

    @Override
    public Optional<Mascota> actualizar(Integer id, Mascota mascota) {
        return mascotaRepository.findById(id).map(actual -> {
            mascota.setId(id);
            // Si el formulario no envía el estado, se conserva el que tenía (no se pierde ADOPTADA)
            if (mascota.getEstado() == null) {
                mascota.setEstado(actual.getEstado());
            }
            return mascotaRepository.save(mascota);
        });
    }

    @Override
    public Optional<Mascota> cambiarEstado(Integer id, EstadoMascota estado) {
        return mascotaRepository.findById(id).map(mascota -> {
            mascota.setEstado(estado);
            return mascotaRepository.save(mascota);
        });
    }

    // @Transactional: todos los cambios van en UNA transacción de la base ms_mascota.
    // Si una mascota no existe o ya fue adoptada, se lanza la excepción ANTES de guardar
    // y no cambia ninguna: "todo o nada".
    @Override
    @Transactional
    public List<Mascota> cambiarEstadoLote(List<Integer> ids, EstadoMascota estado) {
        if (ids == null || ids.isEmpty() || estado == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Faltan los ids o el estado");
        }
        List<Mascota> mascotas = new ArrayList<>();
        for (Integer id : ids) {
            Mascota mascota = mascotaRepository.findById(id)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "No existe la mascota " + id));
            // Solo se puede adoptar lo que está DISPONIBLE (evita adoptar dos veces la misma)
            if (estado == EstadoMascota.ADOPTADA && mascota.getEstado() != EstadoMascota.DISPONIBLE) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La mascota " + mascota.getNombre() + " ya no está disponible");
            }
            mascota.setEstado(estado);
            mascotas.add(mascota);
        }
        return mascotaRepository.saveAll(mascotas);
    }

    @Override
    public void eliminar(Integer id) {
        mascotaRepository.deleteById(id);
    }
}
