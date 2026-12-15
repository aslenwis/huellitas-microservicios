package com.ejemplo.msadoptante;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@OpenAPIDefinition(info = @Info(title = "API Adoptante", version = "1.0",
        description = "Microservicio de personas que desean adoptar"))
public class MsAdoptanteServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(MsAdoptanteServiceApplication.class, args);
    }
}
