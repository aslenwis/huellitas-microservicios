package com.ejemplo.msadopcion.service.impl;

import com.ejemplo.msadopcion.dto.Adoptante;
import com.ejemplo.msadopcion.dto.CambioEstadoLote;
import com.ejemplo.msadopcion.dto.Mascota;
import com.ejemplo.msadopcion.entity.Adopcion;
import com.ejemplo.msadopcion.entity.DetalleAdopcion;
import com.ejemplo.msadopcion.entity.EstadoAdopcion;
import com.ejemplo.msadopcion.feign.AdoptanteFeign;
import com.ejemplo.msadopcion.feign.MascotaFeign;
import com.ejemplo.msadopcion.feign.MascotaFeignFallback;
import com.ejemplo.msadopcion.repository.AdopcionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Pruebas UNITARIAS de la lógica de negocio de ms-adopcion.
// No se levanta Spring, ni la base de datos, ni los otros microservicios:
// Mockito crea "dobles" (mocks) del repositorio y de los clientes Feign,
// y en cada prueba se decide qué responden. Así se prueba SOLO AdopcionServiceImpl.
@ExtendWith(MockitoExtension.class)
class AdopcionServiceImplTest {

    @Mock
    private AdopcionRepository adopcionRepository;
    @Mock
    private MascotaFeign mascotaFeign;
    @Mock
    private AdoptanteFeign adoptanteFeign;

    // Crea el servicio real inyectándole los tres mocks (como haría @RequiredArgsConstructor)
    @InjectMocks
    private AdopcionServiceImpl service;

    // ---------- crear (carrito) ----------

    @Test
    @DisplayName("Crear con dos mascotas DISPONIBLES: queda PENDIENTE con dos detalles")
    void crearConDosMascotas() {
        when(adoptanteFeign.buscarPorId(1)).thenReturn(adoptante(1));
        when(mascotaFeign.buscarPorId(10)).thenReturn(mascota(10, "DISPONIBLE"));
        when(mascotaFeign.buscarPorId(11)).thenReturn(mascota(11, "DISPONIBLE"));
        when(adopcionRepository.save(any(Adopcion.class))).thenAnswer(inv -> inv.getArgument(0));

        Adopcion creada = service.crear(solicitud(1, 10, 11));

        assertEquals(EstadoAdopcion.PENDIENTE, creada.getEstado());
        assertEquals(2, creada.getDetalles().size());
        verify(adopcionRepository).save(any(Adopcion.class));
    }

    @Test
    @DisplayName("Crear sin mascotas: 400 y no se guarda nada")
    void crearSinMascotas() {
        when(adoptanteFeign.buscarPorId(1)).thenReturn(adoptante(1));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(solicitud(1)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(adopcionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Crear con una mascota repetida en el carrito: 400")
    void crearConMascotaRepetida() {
        when(adoptanteFeign.buscarPorId(1)).thenReturn(adoptante(1));
        when(mascotaFeign.buscarPorId(10)).thenReturn(mascota(10, "DISPONIBLE"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(solicitud(1, 10, 10)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(adopcionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Crear con una mascota ya ADOPTADA: 400")
    void crearConMascotaNoDisponible() {
        when(adoptanteFeign.buscarPorId(1)).thenReturn(adoptante(1));
        when(mascotaFeign.buscarPorId(10)).thenReturn(mascota(10, "ADOPTADA"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(solicitud(1, 10)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    @DisplayName("Crear con una mascota que no existe (Feign devuelve null por dismiss404): 400")
    void crearConMascotaInexistente() {
        when(adoptanteFeign.buscarPorId(1)).thenReturn(adoptante(1));
        when(mascotaFeign.buscarPorId(999)).thenReturn(null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(solicitud(1, 999)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    @DisplayName("Crear con ms-mascota caído (responde el fallback): 503")
    void crearConMascotaServicioCaido() {
        when(adoptanteFeign.buscarPorId(1)).thenReturn(adoptante(1));
        when(mascotaFeign.buscarPorId(10)).thenReturn(new MascotaFeignFallback().buscarPorId(10));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(solicitud(1, 10)));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatusCode());
    }

    // ---------- aprobar (Saga) ----------

    @Test
    @DisplayName("Aprobar: el lote pasa a ADOPTADA y luego la solicitud a APROBADA")
    void aprobarOk() {
        Adopcion pendiente = guardada(5, EstadoAdopcion.PENDIENTE, 10, 11);
        when(adopcionRepository.findById(5)).thenReturn(Optional.of(pendiente));
        when(mascotaFeign.buscarPorId(10)).thenReturn(mascota(10, "DISPONIBLE"));
        when(mascotaFeign.buscarPorId(11)).thenReturn(mascota(11, "DISPONIBLE"));
        when(mascotaFeign.cambiarEstadoLote(any())).thenReturn(List.of(mascota(10, "ADOPTADA"), mascota(11, "ADOPTADA")));
        when(adopcionRepository.save(any(Adopcion.class))).thenAnswer(inv -> inv.getArgument(0));

        Adopcion aprobada = service.aprobar(5);

        assertEquals(EstadoAdopcion.APROBADA, aprobada.getEstado());
        // Se envió UNA sola llamada con las dos mascotas y el estado ADOPTADA
        ArgumentCaptor<CambioEstadoLote> lote = ArgumentCaptor.forClass(CambioEstadoLote.class);
        verify(mascotaFeign, times(1)).cambiarEstadoLote(lote.capture());
        assertEquals(List.of(10, 11), lote.getValue().getIds());
        assertEquals("ADOPTADA", lote.getValue().getEstado());
    }

    @Test
    @DisplayName("Aprobar con ms-mascota caído (lote vacío del fallback): 503 y la solicitud NO se aprueba")
    void aprobarConMascotaCaido() {
        Adopcion pendiente = guardada(5, EstadoAdopcion.PENDIENTE, 10);
        when(adopcionRepository.findById(5)).thenReturn(Optional.of(pendiente));
        when(mascotaFeign.buscarPorId(10)).thenReturn(mascota(10, "DISPONIBLE"));
        when(mascotaFeign.cambiarEstadoLote(any())).thenReturn(List.of());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.aprobar(5));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatusCode());
        assertEquals(EstadoAdopcion.PENDIENTE, pendiente.getEstado());
        verify(adopcionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Aprobar y falla el guardado: COMPENSACIÓN, las mascotas vuelven a DISPONIBLE y responde 500")
    void aprobarConCompensacion() {
        Adopcion pendiente = guardada(5, EstadoAdopcion.PENDIENTE, 10, 11);
        when(adopcionRepository.findById(5)).thenReturn(Optional.of(pendiente));
        when(mascotaFeign.buscarPorId(10)).thenReturn(mascota(10, "DISPONIBLE"));
        when(mascotaFeign.buscarPorId(11)).thenReturn(mascota(11, "DISPONIBLE"));
        when(mascotaFeign.cambiarEstadoLote(any())).thenReturn(List.of(mascota(10, "ADOPTADA"), mascota(11, "ADOPTADA")));
        // Simula que la base ms_adopcion falla al guardar la solicitud APROBADA
        when(adopcionRepository.save(any(Adopcion.class))).thenThrow(new RuntimeException("BD caída"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.aprobar(5));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatusCode());
        // Dos llamadas al lote: la primera ADOPTADA (paso 1) y la segunda DISPONIBLE (compensación)
        ArgumentCaptor<CambioEstadoLote> lotes = ArgumentCaptor.forClass(CambioEstadoLote.class);
        verify(mascotaFeign, times(2)).cambiarEstadoLote(lotes.capture());
        assertEquals("ADOPTADA", lotes.getAllValues().get(0).getEstado());
        assertEquals("DISPONIBLE", lotes.getAllValues().get(1).getEstado());
        assertEquals(List.of(10, 11), lotes.getAllValues().get(1).getIds());
    }

    @Test
    @DisplayName("Aprobar una solicitud que ya fue APROBADA: 400 y no se toca ms-mascota")
    void aprobarDosVeces() {
        when(adopcionRepository.findById(5)).thenReturn(Optional.of(guardada(5, EstadoAdopcion.APROBADA, 10)));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.aprobar(5));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(mascotaFeign, never()).cambiarEstadoLote(any());
    }

    @Test
    @DisplayName("Aprobar una solicitud que no existe: 404")
    void aprobarInexistente() {
        when(adopcionRepository.findById(99)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.aprobar(99));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    // ---------- rechazar y consultar ----------

    @Test
    @DisplayName("Rechazar: la solicitud pasa a RECHAZADA y las mascotas no cambian")
    void rechazar() {
        when(adopcionRepository.findById(5)).thenReturn(Optional.of(guardada(5, EstadoAdopcion.PENDIENTE, 10)));
        when(adopcionRepository.save(any(Adopcion.class))).thenAnswer(inv -> inv.getArgument(0));

        Adopcion rechazada = service.rechazar(5, "Sin espacio en casa");

        assertEquals(EstadoAdopcion.RECHAZADA, rechazada.getEstado());
        assertEquals("Sin espacio en casa", rechazada.getObservacion());
        verify(mascotaFeign, never()).cambiarEstadoLote(any());
    }

    @Test
    @DisplayName("Listar por adoptante: solo sus solicitudes, con mascota y adoptante completados")
    void listarPorAdoptante() {
        when(adopcionRepository.findByAdoptanteId(1)).thenReturn(List.of(guardada(5, EstadoAdopcion.APROBADA, 10)));
        when(mascotaFeign.buscarPorId(10)).thenReturn(mascota(10, "ADOPTADA"));
        when(adoptanteFeign.buscarPorId(1)).thenReturn(adoptante(1));

        List<Adopcion> lista = service.listarPorAdoptante(1);

        assertEquals(1, lista.size());
        assertEquals("Mascota 10", lista.get(0).getDetalles().get(0).getMascota().getNombre());
        assertEquals(1, lista.get(0).getAdoptante().getId());
    }

    // ---------- datos de prueba ----------

    private static Adoptante adoptante(int id) {
        Adoptante a = new Adoptante();
        a.setId(id);
        a.setNombres("Ana");
        return a;
    }

    private static Mascota mascota(int id, String estado) {
        Mascota m = new Mascota();
        m.setId(id);
        m.setNombre("Mascota " + id);
        m.setEstado(estado);
        return m;
    }

    // Cuerpo del POST: adoptante + ids de mascotas
    private static Adopcion solicitud(int adoptanteId, int... mascotaIds) {
        Adopcion a = new Adopcion();
        a.setAdoptanteId(adoptanteId);
        List<DetalleAdopcion> detalles = new ArrayList<>();
        for (int id : mascotaIds) {
            DetalleAdopcion d = new DetalleAdopcion();
            d.setMascotaId(id);
            detalles.add(d);
        }
        a.setDetalles(detalles);
        return a;
    }

    // Solicitud que ya está en la base con un estado
    private static Adopcion guardada(int id, EstadoAdopcion estado, int... mascotaIds) {
        Adopcion a = solicitud(1, mascotaIds);
        a.setId(id);
        a.setEstado(estado);
        return a;
    }
}
