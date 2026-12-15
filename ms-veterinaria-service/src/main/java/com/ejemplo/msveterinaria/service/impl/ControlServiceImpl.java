package com.ejemplo.msveterinaria.service.impl;

import com.ejemplo.msveterinaria.dto.Mascota;
import com.ejemplo.msveterinaria.entity.Control;
import com.ejemplo.msveterinaria.feign.MascotaFeign;
import com.ejemplo.msveterinaria.feign.MascotaFeignFallback;
import com.ejemplo.msveterinaria.repository.ControlRepository;
import com.ejemplo.msveterinaria.service.ControlService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ControlServiceImpl implements ControlService {

    private final ControlRepository controlRepository;
    private final MascotaFeign mascotaFeign;

    @Override
    public List<Control> listar() {
        List<Control> controles = controlRepository.findAll();
        controles.forEach(this::completar);
        return controles;
    }

    @Override
    public List<Control> listarPorMascota(Integer mascotaId) {
        List<Control> controles = controlRepository.findByMascotaIdOrderByFechaDesc(mascotaId);
        controles.forEach(this::completar);
        return controles;
    }

    @Override
    public Optional<Control> buscarPorId(Integer id) {
        return controlRepository.findById(id).map(this::completar);
    }

    @Override
    public Control guardar(Control control) {
        Mascota mascota = validarMascota(control.getMascotaId());
        control.setId(null);
        if (control.getFecha() == null) {
            control.setFecha(LocalDate.now());
        }
        Control guardado = controlRepository.save(control);
        guardado.setMascota(mascota);
        return guardado;
    }

    @Override
    public Optional<Control> actualizar(Integer id, Control control) {
        if (!controlRepository.existsById(id)) {
            return Optional.empty();
        }
        Mascota mascota = validarMascota(control.getMascotaId());
        control.setId(id);
        if (control.getFecha() == null) {
            control.setFecha(LocalDate.now());
        }
        Control guardado = controlRepository.save(control);
        guardado.setMascota(mascota);
        return Optional.of(guardado);
    }

    @Override
    public void eliminar(Integer id) {
        controlRepository.deleteById(id);
    }

    // Llena el @Transient. Si ms-mascota cayó, el fallback pone "Servicio no disponible"
    private Control completar(Control control) {
        control.setMascota(mascotaFeign.buscarPorId(control.getMascotaId()));
        return control;
    }

    // No se registra un control de una mascota que no existe.
    // null = no existe (404 en ms-mascota); fallback = servicio caído
    private Mascota validarMascota(Integer mascotaId) {
        if (mascotaId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Falta mascotaId");
        }
        Mascota mascota = mascotaFeign.buscarPorId(mascotaId);
        if (mascota == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No existe la mascota " + mascotaId);
        }
        if (MascotaFeignFallback.NO_DISPONIBLE.equals(mascota.getNombre())) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "ms-mascota-service no disponible");
        }
        return mascota;
    }
}
