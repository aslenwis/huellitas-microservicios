package com.ejemplo.msmascota.repository;

import com.ejemplo.msmascota.entity.Mascota;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MascotaRepository extends JpaRepository<Mascota, Integer> {
}
