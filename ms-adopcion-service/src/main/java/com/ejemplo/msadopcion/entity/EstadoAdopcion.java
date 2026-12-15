package com.ejemplo.msadopcion.entity;

// Toda solicitud nace PENDIENTE; el refugio la aprueba o la rechaza (una sola vez)
public enum EstadoAdopcion {
    PENDIENTE,
    APROBADA,
    RECHAZADA
}
