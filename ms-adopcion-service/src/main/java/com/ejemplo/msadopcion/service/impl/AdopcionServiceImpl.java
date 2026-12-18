package com.ejemplo.msadopcion.service.impl;

import com.ejemplo.msadopcion.dto.Adoptante;
import com.ejemplo.msadopcion.dto.CambioEstadoLote;
import com.ejemplo.msadopcion.dto.Mascota;
import com.ejemplo.msadopcion.entity.Adopcion;
import com.ejemplo.msadopcion.entity.DetalleAdopcion;
import com.ejemplo.msadopcion.entity.EstadoAdopcion;
import com.ejemplo.msadopcion.feign.AdoptanteFeign;
import com.ejemplo.msadopcion.feign.AdoptanteFeignFallback;
import com.ejemplo.msadopcion.feign.MascotaFeign;
import com.ejemplo.msadopcion.feign.MascotaFeignFallback;
import com.ejemplo.msadopcion.repository.AdopcionRepository;
import com.ejemplo.msadopcion.service.AdopcionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Slf4j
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

    // Solicitudes de un adoptante (con sus mascotas completadas por Feign).
    // Las mascotas que "tiene" son las de sus solicitudes APROBADA.
    @Override
    public List<Adopcion> listarPorAdoptante(Integer adoptanteId) {
        List<Adopcion> adopciones = adopcionRepository.findByAdoptanteId(adoptanteId);
        adopciones.forEach(this::completar);
        return adopciones;
    }

    // Paso 1: crear la solicitud PENDIENTE con una o varias mascotas (el "carrito").
    // Body: { "adoptanteId": 1, "observacion": "...", "detalles": [ {"mascotaId": 1}, {"mascotaId": 4} ] }
    @Override
    public Adopcion crear(Adopcion adopcion) {
        Adoptante adoptante = obtenerAdoptante(adopcion.getAdoptanteId());

        List<DetalleAdopcion> detalles = adopcion.getDetalles();
        if (detalles == null || detalles.isEmpty()) {
            throw error(HttpStatus.BAD_REQUEST, "Agregue al menos una mascota a la solicitud");
        }
        // Se valida CADA mascota por Feign: que exista, que esté DISPONIBLE y que no se repita
        Set<Integer> vistas = new HashSet<>();
        for (DetalleAdopcion detalle : detalles) {
            if (!vistas.add(detalle.getMascotaId())) {
                throw error(HttpStatus.BAD_REQUEST, "La mascota " + detalle.getMascotaId() + " está repetida en la solicitud");
            }
            Mascota mascota = obtenerMascota(detalle.getMascotaId());
            if (!DISPONIBLE.equals(mascota.getEstado())) {
                throw error(HttpStatus.BAD_REQUEST, "La mascota " + mascota.getNombre() + " no está disponible");
            }
            detalle.setId(null);
            detalle.setMascota(mascota);
        }

        adopcion.setId(null);
        adopcion.setFecha(LocalDate.now());
        adopcion.setEstado(EstadoAdopcion.PENDIENTE);
        // TRANSACCIÓN LOCAL: save() es transaccional y, por cascade = ALL, inserta la cabecera
        // y todos sus detalles en una sola transacción de ms_adopcion (todo o nada).
        Adopcion guardada = adopcionRepository.save(adopcion);
        guardada.setAdoptante(adoptante);
        return guardada;
    }

    // Paso 3: aprobar = TODAS las mascotas pasan a ADOPTADA y la solicitud a APROBADA.
    // Son dos bases distintas (ms_mascota y ms_adopcion), así que no cabe en una sola
    // transacción: se usa el patrón SAGA (pasos locales + compensación si algo falla).
    @Override
    public Adopcion aprobar(Integer id) {
        Adopcion adopcion = obtenerPendiente(id);
        List<Integer> mascotaIds = adopcion.getDetalles().stream().map(DetalleAdopcion::getMascotaId).toList();

        // Validación previa: puede que otra solicitud ya se haya llevado alguna de las mascotas
        for (Integer mascotaId : mascotaIds) {
            Mascota mascota = obtenerMascota(mascotaId);
            if (!DISPONIBLE.equals(mascota.getEstado())) {
                throw error(HttpStatus.BAD_REQUEST, "La mascota " + mascota.getNombre() + " ya no está disponible");
            }
        }

        // Saga, paso 1 (en ms-mascota): marcar todas como ADOPTADA en UNA transacción de su base.
        // Si ms-mascota está caído, el fallback devuelve una lista vacía y no se aprueba nada.
        List<Mascota> actualizadas = mascotaFeign.cambiarEstadoLote(new CambioEstadoLote(mascotaIds, ADOPTADA));
        if (actualizadas == null || actualizadas.size() != mascotaIds.size()) {
            throw error(HttpStatus.SERVICE_UNAVAILABLE, "No se pudieron marcar las mascotas como ADOPTADA: servicio no disponible");
        }

        // Saga, paso 2 (aquí): guardar la solicitud APROBADA.
        // Si falla, COMPENSACIÓN: deshacer el paso 1 devolviendo las mascotas a DISPONIBLE.
        try {
            adopcion.setEstado(EstadoAdopcion.APROBADA);
            return completar(adopcionRepository.save(adopcion));
        } catch (RuntimeException e) {
            log.error("No se pudo aprobar la solicitud {}; se compensa devolviendo las mascotas {} a DISPONIBLE", id, mascotaIds);
            mascotaFeign.cambiarEstadoLote(new CambioEstadoLote(mascotaIds, DISPONIBLE));
            throw error(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo aprobar la solicitud; las mascotas volvieron a DISPONIBLE");
        }
    }

    // Rechazar solo cambia la solicitud; las mascotas siguen DISPONIBLES
    @Override
    public Adopcion rechazar(Integer id, String observacion) {
        Adopcion adopcion = obtenerPendiente(id);
        adopcion.setEstado(EstadoAdopcion.RECHAZADA);
        if (observacion != null && !observacion.isBlank()) {
            adopcion.setObservacion(observacion);
        }
        return completar(adopcionRepository.save(adopcion));
    }

    // Borra la cabecera y, por cascade, sus detalles
    @Override
    public void eliminar(Integer id) {
        adopcionRepository.deleteById(id);
    }

    // ---------- auxiliares ----------

    // Paso 2: llena los @Transient. Si un servicio cayó, el fallback pone "Servicio no disponible"
    private Adopcion completar(Adopcion adopcion) {
        adopcion.getDetalles().forEach(d -> d.setMascota(mascotaFeign.buscarPorId(d.getMascotaId())));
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
        if (MascotaFeignFallback.NO_DISPONIBLE.equals(mascota.getNombre())) {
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

    // ResponseStatusException: Spring responde con ese código HTTP y el mensaje
    private ResponseStatusException error(HttpStatus status, String mensaje) {
        return new ResponseStatusException(status, mensaje);
    }
}
