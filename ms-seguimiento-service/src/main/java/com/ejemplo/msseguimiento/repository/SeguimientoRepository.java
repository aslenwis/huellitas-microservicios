package com.ejemplo.msseguimiento.repository;

import com.ejemplo.msseguimiento.entity.Seguimiento;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;

// MongoRepository en vez de JpaRepository; el tipo del id es String
public interface SeguimientoRepository extends MongoRepository<Seguimiento, String> {
    boolean existsByAdopcionId(Integer adopcionId);
    Optional<Seguimiento> findByAdopcionId(Integer adopcionId);
}
