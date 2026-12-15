package com.ejemplo.msadopcion.dto;

import lombok.Data;

// Copia de los datos que devuelve ms-adoptante-service. No es entidad: no se guarda aquí.
@Data
public class Adoptante {
    private Integer id;
    private String dni;
    private String nombres;
    private String apellidos;
    private String telefono;
    private String correo;
    private String direccion;
}
