package com.ejemplo.msmascota.service.impl;

import com.ejemplo.msmascota.entity.EstadoMascota;
import com.ejemplo.msmascota.entity.Mascota;
import com.ejemplo.msmascota.repository.MascotaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Pruebas UNITARIAS de MascotaServiceImpl con el repositorio simulado (Mockito), sin base de datos.
@ExtendWith(MockitoExtension.class)
class MascotaServiceImplTest {

    @Mock
    private MascotaRepository mascotaRepository;

    @InjectMocks
    private MascotaServiceImpl service;

    @Test
    @DisplayName("Guardar: ignora el id recibido y la mascota entra DISPONIBLE")
    void guardarNuevaDisponible() {
        when(mascotaRepository.save(any(Mascota.class))).thenAnswer(inv -> inv.getArgument(0));
        Mascota nueva = mascota(0, EstadoMascota.ADOPTADA);

        Mascota guardada = service.guardar(nueva);

        assertNull(guardada.getId());
        assertEquals(EstadoMascota.DISPONIBLE, guardada.getEstado());
    }

    @Test
    @DisplayName("Actualizar sin estado: conserva el estado que tenía (no se pierde ADOPTADA)")
    void actualizarConservaEstado() {
        when(mascotaRepository.findById(1)).thenReturn(Optional.of(mascota(1, EstadoMascota.ADOPTADA)));
        when(mascotaRepository.save(any(Mascota.class))).thenAnswer(inv -> inv.getArgument(0));

        Mascota cambios = mascota(1, null);
        Mascota actualizada = service.actualizar(1, cambios).orElseThrow();

        assertEquals(EstadoMascota.ADOPTADA, actualizada.getEstado());
    }

    @Test
    @DisplayName("Lote ADOPTADA con todas DISPONIBLES: cambian todas")
    void loteOk() {
        when(mascotaRepository.findById(1)).thenReturn(Optional.of(mascota(1, EstadoMascota.DISPONIBLE)));
        when(mascotaRepository.findById(2)).thenReturn(Optional.of(mascota(2, EstadoMascota.DISPONIBLE)));
        when(mascotaRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        List<Mascota> resultado = service.cambiarEstadoLote(List.of(1, 2), EstadoMascota.ADOPTADA);

        assertEquals(2, resultado.size());
        resultado.forEach(m -> assertEquals(EstadoMascota.ADOPTADA, m.getEstado()));
    }

    @Test
    @DisplayName("Lote con una mascota ya ADOPTADA: 400 y NO se guarda ninguna (todo o nada)")
    void loteTodoONada() {
        when(mascotaRepository.findById(1)).thenReturn(Optional.of(mascota(1, EstadoMascota.DISPONIBLE)));
        when(mascotaRepository.findById(2)).thenReturn(Optional.of(mascota(2, EstadoMascota.ADOPTADA)));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.cambiarEstadoLote(List.of(1, 2), EstadoMascota.ADOPTADA));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(mascotaRepository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("Lote con una mascota inexistente: 400 y no se guarda ninguna")
    void loteConInexistente() {
        when(mascotaRepository.findById(1)).thenReturn(Optional.of(mascota(1, EstadoMascota.DISPONIBLE)));
        when(mascotaRepository.findById(99)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.cambiarEstadoLote(List.of(1, 99), EstadoMascota.ADOPTADA));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(mascotaRepository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("Compensación (lote DISPONIBLE): devuelve a DISPONIBLE mascotas ADOPTADAS")
    void loteCompensacion() {
        when(mascotaRepository.findById(1)).thenReturn(Optional.of(mascota(1, EstadoMascota.ADOPTADA)));
        when(mascotaRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        List<Mascota> resultado = service.cambiarEstadoLote(List.of(1), EstadoMascota.DISPONIBLE);

        assertEquals(EstadoMascota.DISPONIBLE, resultado.get(0).getEstado());
    }

    private static Mascota mascota(int id, EstadoMascota estado) {
        Mascota m = new Mascota();
        m.setId(id);
        m.setNombre("Mascota " + id);
        m.setEspecie("Perro");
        m.setEdad(2);
        m.setSexo("Macho");
        m.setEstado(estado);
        return m;
    }
}
