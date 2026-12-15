package com.ejemplo.msseguimiento.service.impl;

import com.ejemplo.msseguimiento.dto.Adopcion;
import com.ejemplo.msseguimiento.entity.Seguimiento;
import com.ejemplo.msseguimiento.entity.Visita;
import com.ejemplo.msseguimiento.feign.AdopcionFeign;
import com.ejemplo.msseguimiento.feign.AdopcionFeignFallback;
import com.ejemplo.msseguimiento.repository.SeguimientoRepository;
import com.ejemplo.msseguimiento.service.SeguimientoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SeguimientoServiceImpl implements SeguimientoService {

    private final SeguimientoRepository seguimientoRepository;
    private final AdopcionFeign adopcionFeign;

    @Override
    public List<Seguimiento> listar() {
        List<Seguimiento> seguimientos = seguimientoRepository.findAll();
        seguimientos.forEach(this::completar);
        return seguimientos;
    }

    @Override
    public Optional<Seguimiento> buscarPorId(String id) {
        return seguimientoRepository.findById(id).map(this::completar);
    }

    @Override
    public Optional<Seguimiento> buscarPorAdopcion(Integer adopcionId) {
        return seguimientoRepository.findByAdopcionId(adopcionId).map(this::completar);
    }

    // Paso 4 del flujo: solo una adopción APROBADA tiene seguimiento, y solo uno
    @Override
    public Seguimiento crear(Integer adopcionId) {
        if (adopcionId == null) {
            throw error(HttpStatus.BAD_REQUEST, "Falta adopcionId");
        }
        Adopcion adopcion = adopcionFeign.buscarPorId(adopcionId);
        if (adopcion == null) {
            throw error(HttpStatus.BAD_REQUEST, "No existe la adopción " + adopcionId);
        }
        if (AdopcionFeignFallback.NO_DISPONIBLE.equals(adopcion.getEstado())) {
            throw error(HttpStatus.SERVICE_UNAVAILABLE, "ms-adopcion-service no disponible");
        }
        if (!"APROBADA".equals(adopcion.getEstado())) {
            throw error(HttpStatus.BAD_REQUEST, "La adopción " + adopcionId + " no está APROBADA");
        }
        if (seguimientoRepository.existsByAdopcionId(adopcionId)) {
            throw error(HttpStatus.CONFLICT, "La adopción " + adopcionId + " ya tiene seguimiento");
        }

        Seguimiento seguimiento = new Seguimiento();
        seguimiento.setAdopcionId(adopcionId);
        seguimiento.setFechaInicio(LocalDate.now());
        Seguimiento guardado = seguimientoRepository.save(seguimiento);
        guardado.setAdopcion(adopcion);
        return guardado;
    }

    // Agrega la visita a la lista embebida y guarda el documento completo
    @Override
    public Optional<Seguimiento> agregarVisita(String id, Visita visita) {
        return seguimientoRepository.findById(id).map(seguimiento -> {
            if (visita.getFecha() == null) {
                visita.setFecha(LocalDate.now());
            }
            seguimiento.getVisitas().add(visita);
            return completar(seguimientoRepository.save(seguimiento));
        });
    }

    @Override
    public void eliminar(String id) {
        seguimientoRepository.deleteById(id);
    }

    // Llena el @Transient. Si ms-adopcion cayó, el fallback pone "Servicio no disponible"
    private Seguimiento completar(Seguimiento seguimiento) {
        seguimiento.setAdopcion(adopcionFeign.buscarPorId(seguimiento.getAdopcionId()));
        return seguimiento;
    }

    private ResponseStatusException error(HttpStatus status, String mensaje) {
        return new ResponseStatusException(status, mensaje);
    }
}
