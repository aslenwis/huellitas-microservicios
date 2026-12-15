package com.ejemplo.msadoptante.repository;

import com.ejemplo.msadoptante.entity.Adoptante;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdoptanteRepository extends JpaRepository<Adoptante, Integer> {
    // Spring Data arma la consulta a partir del nombre del método
    boolean existsByDni(String dni);
}
