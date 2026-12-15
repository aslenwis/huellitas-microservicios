package com.ejemplo.msseguimiento.dto;

import lombok.Data;

// Solo los datos de la mascota que interesan para mostrar el seguimiento
// (Jackson ignora los campos que vienen y no están aquí)
@Data
public class Mascota {
    private Integer id;
    private String nombre;
    private String especie;
    private String fotoUrl;
}
