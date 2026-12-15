package com.ejemplo.msadopcion.service.impl;

import com.ejemplo.msadopcion.dto.Adoptante;
import com.ejemplo.msadopcion.dto.Mascota;
import com.ejemplo.msadopcion.entity.Adopcion;
import com.ejemplo.msadopcion.entity.EstadoAdopcion;
import com.ejemplo.msadopcion.feign.AdoptanteFeign;
import com.ejemplo.msadopcion.feign.AdoptanteFeignFallback;
import com.ejemplo.msadopcion.feign.MascotaFeign;
import com.ejemplo.msadopcion.feign.MascotaFeignFallback;
import com.ejemplo.msadopcion.repository.AdopcionRepository;
import com.ejemplo.msadopcion.service.AdopcionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AdopcionServiceImpl implements AdopcionService {

    private static final String DISPONIBLE = "DISPONIBLE";
    private static final String ADOPTADA = "ADOPTADA";

    private final AdopcionRepository adopcionRepository;
    private final MascotaFeign mascotaFeign;
    private final AdoptanteFeign adoptanteFeign;

    @Override
    public List<Adopcion> listar() {
        List<Adopcion> adopciones = adopcionRepository.findAll();
        adopciones.forEach(this::completar);
        return adopciones;
    }

    @Override
    public Optional<Adopcion> buscarPorId(Integer id) {
        return adopcionRepository.findById(id).map(this::completar);
    }

    // Paso 1 del flujo: crear la solicitud PENDIENTE después de validar por Feign
    @Override
    public Adopcion crear(Adopcion adopcion) {
        Mascota mascota = obtenerMascota(adopcion.getMascotaId());
        if (!DISPONIBLE.equals(mascota.getEstado())) {
            throw error(HttpStatus.BAD_REQUEST, "La mascota " + mascota.getNombre() + " no está disponible");
        }
        Adoptante adoptante = obtenerAdoptante(adopcion.getAdoptanteId());

        adopcion.setId(null);
        adopcion.setFecha(LocalDate.now());
        adopcion.setEstado(EstadoAdopcion.PENDIENTE);
        Adopcion guardada = adopcionRepository.save(adopcion);
        guardada.setMascota(mascota);
        guardada.setAdoptante(adoptante);
        return guardada;
    }

    // Paso 3: aprobar = solicitud APROBADA + mascota ADOPTADA (PUT por Feign)
    @Override
    public Adopcion aprobar(Integer id) {
        Adopcion adopcion = obtenerPendiente(id);

        // Puede que otra solicitud de la misma mascota ya se haya aprobado
        Mascota mascota = obtenerMascota(adopcion.getMascotaId());
        if (!DISPONIBLE.equals(mascota.getEstado())) {
            throw error(HttpStatus.BAD_REQUEST, "La mascota " + mascota.getNombre() + " ya no está disponible");
        }

        // Primero se marca la mascota; si ms-mascota está caído no se aprueba nada
        Mascota actualizada = mascotaFeign.cambiarEstado(adopcion.getMascotaId(), ADOPTADA);
        if (actualizada == null || esFallback(actualizada)) {
            throw error(HttpStatus.SERVICE_UNAVAILABLE, "No se pudo marcar la mascota como ADOPTADA: servicio no disponible");
        }

        adopcion.setEstado(EstadoAdopcion.APROBADA);
        return completar(adopcionRepository.save(adopcion));
    }

    // Rechazar solo cambia la solicitud; la mascota sigue DISPONIBLE
    @Override
    public Adopcion rechazar(Integer id, String observacion) {
        Adopcion adopcion = obtenerPendiente(id);
        adopcion.setEstado(EstadoAdopcion.RECHAZADA);
        if (observacion != null && !observacion.isBlank()) {
            adopcion.setObservacion(observacion);
        }
        return completar(adopcionRepository.save(adopcion));
    }

    @Override
    public void eliminar(Integer id) {
        adopcionRepository.deleteById(id);
    }

    // ---------- auxiliares ----------

    // Paso 2: llena los @Transient. Si un servicio cayó, el fallback pone "Servicio no disponible"
    private Adopcion completar(Adopcion adopcion) {
        adopcion.setMascota(mascotaFeign.buscarPorId(adopcion.getMascotaId()));
        adopcion.setAdoptante(adoptanteFeign.buscarPorId(adopcion.getAdoptanteId()));
        return adopcion;
    }

    private Adopcion obtenerPendiente(Integer id) {
        Adopcion adopcion = adopcionRepository.findById(id)
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "No existe la solicitud " + id));
        if (adopcion.getEstado() != EstadoAdopcion.PENDIENTE) {
            throw error(HttpStatus.BAD_REQUEST, "La solicitud ya fue " + adopcion.getEstado());
        }
        return adopcion;
    }

    // null = no existe (404 en ms-mascota); fallback = servicio caído
    private Mascota obtenerMascota(Integer mascotaId) {
        if (mascotaId == null) {
            throw error(HttpStatus.BAD_REQUEST, "Falta mascotaId");
        }
        Mascota mascota = mascotaFeign.buscarPorId(mascotaId);
        if (mascota == null) {
            throw error(HttpStatus.BAD_REQUEST, "No existe la mascota " + mascotaId);
        }
        if (esFallback(mascota)) {
            throw error(HttpStatus.SERVICE_UNAVAILABLE, "ms-mascota-service no disponible");
        }
        return mascota;
    }

    private Adoptante obtenerAdoptante(Integer adoptanteId) {
        if (adoptanteId == null) {
            throw error(HttpStatus.BAD_REQUEST, "Falta adoptanteId");
        }
        Adoptante adoptante = adoptanteFeign.buscarPorId(adoptanteId);
        if (adoptante == null) {
            throw error(HttpStatus.BAD_REQUEST, "No existe el adoptante " + adoptanteId);
        }
        if (AdoptanteFeignFallback.NO_DISPONIBLE.equals(adoptante.getNombres())) {
            throw error(HttpStatus.SERVICE_UNAVAILABLE, "ms-adoptante-service no disponible");
        }
        return adoptante;
    }

    private boolean esFallback(Mascota mascota) {
        return MascotaFeignFallback.NO_DISPONIBLE.equals(mascota.getNombre());
    }

    // ResponseStatusException: Spring responde con ese código HTTP y el mensaje
    private ResponseStatusException error(HttpStatus status, String mensaje) {
        return new ResponseStatusException(status, mensaje);
    }
}
