package com.ejemplo.msmascota.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Data;

@Entity
@Data
public class Mascota {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String nombre;
    private String especie;   // Perro, Gato...
    private String raza;
    private Integer edad;     // en años
    private String sexo;      // Macho / Hembra
    private String fotoUrl;   // solo el enlace a la imagen; Angular la muestra con <img [src]>

    // STRING guarda el texto ("DISPONIBLE") en vez del número de orden: se lee mejor en la BD
    @Enumerated(EnumType.STRING)
    private EstadoMascota estado;
}
