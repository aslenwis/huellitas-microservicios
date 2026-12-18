package com.ejemplo.msadoptante.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

// Las reglas de jakarta.validation se revisan con @Valid en el controller (400 si no cumplen)
@Entity
@Data
public class Adoptante {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // Una persona = un DNI: la BD no permite dos adoptantes con el mismo DNI
    @Column(unique = true, length = 8)
    @NotBlank(message = "El DNI es obligatorio")
    @Pattern(regexp = "\\d{8}", message = "El DNI debe tener exactamente 8 dígitos")
    private String dni;

    @NotBlank(message = "Los nombres son obligatorios")
    @Size(max = 80, message = "Los nombres admiten como máximo 80 caracteres")
    private String nombres;

    @NotBlank(message = "Los apellidos son obligatorios")
    @Size(max = 80, message = "Los apellidos admiten como máximo 80 caracteres")
    private String apellidos;

    // Opcional; si se envía, 9 dígitos (celular)
    @Pattern(regexp = "^$|^\\d{9}$", message = "El teléfono debe tener 9 dígitos")
    private String telefono;

    @Email(message = "El correo no tiene un formato válido")
    @Size(max = 100, message = "El correo admite como máximo 100 caracteres")
    private String correo;

    @Size(max = 150, message = "La dirección admite como máximo 150 caracteres")
    private String direccion;
}
