package com.ejemplo.msadopcion.repository;

import com.ejemplo.msadopcion.entity.Adopcion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdopcionRepository extends JpaRepository<Adopcion, Integer> {
}
