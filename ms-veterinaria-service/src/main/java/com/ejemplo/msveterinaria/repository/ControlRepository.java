package com.ejemplo.msveterinaria.repository;

import com.ejemplo.msveterinaria.entity.Control;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ControlRepository extends JpaRepository<Control, Integer> {
    // Historial de una mascota, del más reciente al más antiguo
    List<Control> findByMascotaIdOrderByFechaDesc(Integer mascotaId);
}
