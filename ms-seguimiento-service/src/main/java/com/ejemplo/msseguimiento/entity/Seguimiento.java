package com.ejemplo.msseguimiento.entity;

import com.ejemplo.msseguimiento.dto.Adopcion;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Un documento por adopción aprobada, con TODAS sus visitas dentro (lista embebida).
// Por esto se eligió MongoDB: el número de visitas es variable y se lee todo junto, sin JOIN.
@Document(collection = "seguimiento")
@Data
public class Seguimiento {
    // En MongoDB el id es un String (ObjectId), no un número autoincremental
    @Id
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private String id;

    // Referencia a ms-adopcion-service: solo el ID
    @NotNull(message = "Falta adopcionId")
    private Integer adopcionId;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDate fechaInicio;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private List<Visita> visitas = new ArrayList<>();

    // No se guarda en MongoDB: se llena con Feign al consultar
    @Transient
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Adopcion adopcion;
}
