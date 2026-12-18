package com.ejemplo.msmascota.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

// Las anotaciones de jakarta.validation se revisan con @Valid en el controller:
// si un dato no cumple, el servicio responde 400 con el mensaje (aunque no se use Angular).
@Entity
@Data
public class Mascota {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 60, message = "El nombre admite como máximo 60 caracteres")
    private String nombre;

    @NotBlank(message = "La especie es obligatoria")
    @Size(max = 30, message = "La especie admite como máximo 30 caracteres")
    private String especie;   // Perro, Gato...

    @Size(max = 60, message = "La raza admite como máximo 60 caracteres")
    private String raza;

    @NotNull(message = "La edad es obligatoria")
    @Min(value = 0, message = "La edad no puede ser negativa")
    @Max(value = 30, message = "La edad no puede ser mayor a 30 años")
    private Integer edad;     // en años

    @NotBlank(message = "El sexo es obligatorio")
    @Pattern(regexp = "Macho|Hembra", message = "El sexo debe ser Macho o Hembra")
    private String sexo;

    // Solo el enlace a la imagen; Angular la muestra con <img [src]>.
    // 255 = tamaño de la columna varchar: un enlace más largo daría error 500 en la BD.
    @Size(max = 255, message = "El enlace de la foto admite como máximo 255 caracteres")
    @Pattern(regexp = "^$|^https?://.+", message = "El enlace de la foto debe empezar con http:// o https://")
    private String fotoUrl;

    // STRING guarda el texto ("DISPONIBLE") en vez del número de orden: se lee mejor en la BD
    @Enumerated(EnumType.STRING)
    private EstadoMascota estado;
}
