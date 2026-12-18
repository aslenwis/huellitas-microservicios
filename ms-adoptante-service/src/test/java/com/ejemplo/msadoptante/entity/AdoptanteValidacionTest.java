package com.ejemplo.msadoptante.entity;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertTrue;

// Pruebas UNITARIAS de las reglas de validación de Adoptante (@NotBlank, @Pattern, @Email).
// Se usa el mismo validador que aplica @Valid en el controller, pero sin levantar Spring.
class AdoptanteValidacionTest {

    private static Validator validator;

    @BeforeAll
    static void crearValidador() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    @DisplayName("Adoptante con todos los datos correctos: sin errores")
    void adoptanteValido() {
        assertTrue(errores(valido()).isEmpty());
    }

    @Test
    @DisplayName("DNI con 7 dígitos: error")
    void dniCorto() {
        Adoptante a = valido();
        a.setDni("1234567");
        assertTrue(errores(a).contains("El DNI debe tener exactamente 8 dígitos"));
    }

    @Test
    @DisplayName("Nombres vacíos: error")
    void nombresVacios() {
        Adoptante a = valido();
        a.setNombres(" ");
        assertTrue(errores(a).contains("Los nombres son obligatorios"));
    }

    @Test
    @DisplayName("Correo sin @: error")
    void correoInvalido() {
        Adoptante a = valido();
        a.setCorreo("ana.correo.com");
        assertTrue(errores(a).contains("El correo no tiene un formato válido"));
    }

    @Test
    @DisplayName("Teléfono con letras: error; teléfono vacío: permitido (es opcional)")
    void telefono() {
        Adoptante a = valido();
        a.setTelefono("condori");
        assertTrue(errores(a).contains("El teléfono debe tener 9 dígitos"));
        a.setTelefono("");
        assertTrue(errores(a).isEmpty());
    }

    private static Adoptante valido() {
        Adoptante a = new Adoptante();
        a.setDni("74125836");
        a.setNombres("Ana");
        a.setApellidos("Quispe Mamani");
        a.setTelefono("951000111");
        a.setCorreo("ana@correo.com");
        a.setDireccion("Jr. Lima 123, Juliaca");
        return a;
    }

    private static Set<String> errores(Adoptante a) {
        return validator.validate(a).stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.toSet());
    }
}
