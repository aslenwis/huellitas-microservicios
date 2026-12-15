package com.ejemplo.msadopcion.dto;

import lombok.Data;

// Copia de los datos que devuelve ms-mascota-service. No es entidad: no se guarda aquí.
@Data
public class Mascota {
    private Integer id;
    private String nombre;
    private String especie;
    private String raza;
    private Integer edad;
    private String sexo;
    private String fotoUrl;
    private String estado;   // DISPONIBLE / ADOPTADA (como texto, no hace falta copiar el enum)
}
