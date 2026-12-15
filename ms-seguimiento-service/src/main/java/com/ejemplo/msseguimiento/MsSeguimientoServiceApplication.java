package com.ejemplo.msseguimiento;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
@OpenAPIDefinition(info = @Info(title = "API Seguimiento", version = "1.0",
        description = "Seguimiento post-adopción (MongoDB): un documento por adopción con sus visitas"))
public class MsSeguimientoServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(MsSeguimientoServiceApplication.class, args);
    }
}
