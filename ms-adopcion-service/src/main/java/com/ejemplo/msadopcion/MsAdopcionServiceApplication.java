package com.ejemplo.msadopcion;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
@OpenAPIDefinition(info = @Info(title = "API Adopción", version = "1.0",
        description = "Solicitudes de adopción: valida con mascota y adoptante por Feign"))
public class MsAdopcionServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(MsAdopcionServiceApplication.class, args);
    }
}
