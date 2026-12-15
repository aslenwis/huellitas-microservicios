package com.ejemplo.msveterinaria.service;

import com.ejemplo.msveterinaria.entity.Control;
import java.util.List;
import java.util.Optional;

public interface ControlService {
    List<Control> listar();
    List<Control> listarPorMascota(Integer mascotaId);
    Optional<Control> buscarPorId(Integer id);
    Control guardar(Control control);
    Optional<Control> actualizar(Integer id, Control control);
    void eliminar(Integer id);
}
