package com.ejemplo.msmascota.service.impl;

import com.ejemplo.msmascota.entity.EstadoMascota;
import com.ejemplo.msmascota.entity.Mascota;
import com.ejemplo.msmascota.repository.MascotaRepository;
import com.ejemplo.msmascota.service.MascotaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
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

    @Override
    public void eliminar(Integer id) {
        mascotaRepository.deleteById(id);
    }
}
