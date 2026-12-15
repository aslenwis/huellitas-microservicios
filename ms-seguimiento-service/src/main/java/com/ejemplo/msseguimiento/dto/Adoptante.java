package com.ejemplo.msseguimiento.dto;

import lombok.Data;

// Solo los datos del adoptante que interesan para mostrar el seguimiento
@Data
public class Adoptante {
    private Integer id;
    private String dni;
    private String nombres;
    private String apellidos;
    private String telefono;
    private String direccion;
}
