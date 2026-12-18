package com.ejemplo.msseguimiento.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

// Convierte los errores de validación en un 400 con un "message" legible.
// Sin esta clase Spring responde "Validation failed for object=...", que no sirve al usuario.
// Usa la misma forma que el error por defecto de Spring (timestamp, status, error, message, path),
// así el errorInterceptor de Angular lo muestra igual que los ResponseStatusException.
@RestControllerAdvice
public class ManejadorErrores {

    // Falla una anotación (@NotBlank, @Size, @Pattern...) de un body marcado con @Valid
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validacion(MethodArgumentNotValidException ex,
                                                          HttpServletRequest request) {
        String mensaje = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getDefaultMessage())
                .distinct()
                .collect(Collectors.joining("; "));
        return respuesta(mensaje, request);
    }

    // JSON mal formado o valor que no existe en un enum (p. ej. "tipo": "OTRO")
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> jsonInvalido(HttpMessageNotReadableException ex,
                                                            HttpServletRequest request) {
        return respuesta("El cuerpo de la petición no es válido (revise el JSON y los valores permitidos)", request);
    }

    private ResponseEntity<Map<String, Object>> respuesta(String mensaje, HttpServletRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", 400);
        body.put("error", "Bad Request");
        body.put("message", mensaje);
        body.put("path", request.getRequestURI());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }
}
