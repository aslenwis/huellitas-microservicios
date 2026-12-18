package com.ejemplo.msadopcion.repository;

import com.ejemplo.msadopcion.entity.Adopcion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AdopcionRepository extends JpaRepository<Adopcion, Integer> {

    // Spring Data arma la consulta a partir del nombre del método:
    // SELECT * FROM adopcion WHERE adoptante_id = ?
    List<Adopcion> findByAdoptanteId(Integer adoptanteId);
}
