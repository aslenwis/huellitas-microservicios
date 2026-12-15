package com.ejemplo.msveterinaria;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
@OpenAPIDefinition(info = @Info(title = "API Veterinaria", version = "1.0",
        description = "Controles y vacunas de las mascotas"))
public class MsVeterinariaServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(MsVeterinariaServiceApplication.class, args);
    }
}
