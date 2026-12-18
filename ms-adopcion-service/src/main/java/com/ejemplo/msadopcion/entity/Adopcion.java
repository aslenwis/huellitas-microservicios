package com.ejemplo.msadopcion.entity;

import com.ejemplo.msadopcion.dto.Adoptante;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Transient;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// CABECERA de una solicitud de adopción (como la cabecera de una venta o un carrito):
// quién adopta, cuándo, en qué estado está. Las mascotas van en la lista "detalles".
// Una adopción de una sola mascota es simplemente una solicitud con un detalle.
// READ_ONLY: Swagger no muestra estos campos en el ejemplo del POST (los pone el servicio).
@Entity
@Data
public class Adopcion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Integer id;

    // Referencia a otro microservicio: solo el ID (cada servicio tiene su propia BD, no hay FK)
    @NotNull(message = "Falta adoptanteId")
    private Integer adoptanteId;

    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDate fecha;

    @Enumerated(EnumType.STRING)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private EstadoAdopcion estado;

    @Size(max = 255, message = "La observación admite como máximo 255 caracteres")
    private String observacion;

    // DETALLE: una fila por mascota en la tabla detalle_adopcion (columna adopcion_id).
    // cascade = ALL: al guardar o borrar la cabecera se guardan o borran sus detalles
    // en la MISMA transacción. orphanRemoval: un detalle no existe sin su cabecera.
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "adopcion_id")
    @NotEmpty(message = "Agregue al menos una mascota a la solicitud")
    @Valid  // valida también cada detalle (que traiga mascotaId)
    private List<DetalleAdopcion> detalles = new ArrayList<>();

    // No es columna: se llena con Feign al consultar
    @Transient
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Adoptante adoptante;
}
