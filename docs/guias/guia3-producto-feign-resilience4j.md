# Guía práctica 3: ms-producto con MySQL, OpenFeign, Circuit Breaker (Resilience4j) y LoadBalancer

Mtro. Noe Wilber Tipo Mamani

Escuela Profesional de Ingeniería de Software y Sistemas, Universidad Nacional de Juliaca

27 de noviembre de 2026

## Paso 0. Arquitectura, base de datos y creación del proyecto

Requisito: Guías 1 y 2 funcionando (Config Server, Eureka, Gateway y ms-catalogo-service).

**Figura 1**

Comunicación de ms-producto-service con OpenFeign, Circuit Breaker y LoadBalancer

Nota. ms-producto-service guarda productos en MySQL y obtiene el nombre de la categoría llamando a ms-catalogo-service con Feign; si el catálogo no responde, el Circuit Breaker devuelve el fallback.

**Tabla 1**

Componentes y puertos

| Componente | Puerto | Rol |
|---|---|---|
| ms-producto-service | 8083 | CRUD de Producto en MySQL, llama al catálogo con Feign |
| ms-catalogo-service (instancia 1) | 8081 | Responde las categorías |
| ms-catalogo-service (instancia 2) | 8082 | Segunda instancia para probar el LoadBalancer |
| MySQL | 3306 | Base de datos ms_producto |

1. Crear la base de datos en MySQL (instalado en la máquina, MySQL Workbench o consola):

```
CREATE DATABASE ms_producto;
```

2. Crear el proyecto en [start.spring.io](https://start.spring.io) con Maven, Java, Boot 4.1.2, Group `com.ejemplo`, Jar, YAML y Java 17:

**Tabla 2**

Datos del proyecto ms-producto-service

| Campo | Valor |
|---|---|
| Artifact / Name | ms-producto-service |
| Package name | com.ejemplo.msproducto |
| Dependencias (Add Dependencies) | Spring Web, Spring Data JPA, MySQL Driver, Lombok, Config Client, Eureka Discovery Client, OpenFeign, Resilience4J, Cloud LoadBalancer |

**Tabla 3**

Starters de las dependencias nuevas

| Dependencia en Initializr | Starter / artefacto |
|---|---|
| MySQL Driver | mysql-connector-j |
| OpenFeign | spring-cloud-starter-openfeign |
| Resilience4J | spring-cloud-starter-circuitbreaker-resilience4j |
| Cloud LoadBalancer | spring-cloud-starter-loadbalancer |
| (manual) | springdoc-openapi-starter-webmvc-ui 3.2.0 |

Versiones: las mismas de las Guías 1 y 2. OpenFeign, Resilience4j y LoadBalancer no llevan versión: las gestiona el BOM de Spring Cloud 2025.1.4 (Spring, s.f.-a).

## Parte A. ms-producto-service: pom y configuración

1. Reemplazar el `pom.xml` completo:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
 
    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>4.1.2</version>
        <relativePath/>
    </parent>
 
    <groupId>com.ejemplo</groupId>
    <artifactId>ms-producto-service</artifactId>
    <version>0.0.1-SNAPSHOT</version>
    <name>ms-producto-service</name>
    <description>ms-producto-service</description>
 
    <properties>
        <java.version>17</java.version>
        <spring-cloud.version>2025.1.4</spring-cloud.version>
        <springdoc.version>3.2.0</springdoc.version>
    </properties>
 
    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-webmvc</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-config</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-openfeign</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-circuitbreaker-resilience4j</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-loadbalancer</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springdoc</groupId>
            <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
            <version>${springdoc.version}</version>
        </dependency>
        <dependency>
            <groupId>com.mysql</groupId>
            <artifactId>mysql-connector-j</artifactId>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>
 
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
 
    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.springframework.cloud</groupId>
                <artifactId>spring-cloud-dependencies</artifactId>
                <version>${spring-cloud.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>
 
    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <configuration>
                    <annotationProcessorPaths>
                        <path>
                            <groupId>org.projectlombok</groupId>
                            <artifactId>lombok</artifactId>
                        </path>
                    </annotationProcessorPaths>
                </configuration>
            </plugin>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <excludes>
                        <exclude>
                            <groupId>org.projectlombok</groupId>
                            <artifactId>lombok</artifactId>
                        </exclude>
                    </excludes>
                </configuration>
            </plugin>
        </plugins>
    </build>
 
</project>
```

2. `src/main/resources/application.yml` (local):

```yaml
spring:
  application:
    name: ms-producto-service
  profiles:
    active: development
  config:
    import: optional:configserver:http://root:123456@localhost:7070
```

3. En GitHub, crear `config-data/ms-producto-service-development.yml`:

```yaml
server:
  port: 8083
 
springdoc:
  api-docs:
    enabled: true
  swagger-ui:
    enabled: true
    path: /doc/swagger-ui.html
 
spring:
  jpa:
    hibernate:
      ddl-auto: update
    generate-ddl: true
    show-sql: true
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/ms_producto?useSSL=false&allowPublicKeyRetrieval=true
    username: root
    password: 123456
  cloud:
    openfeign:
      circuitbreaker:
        enabled: true
 
eureka:
  client:
    service-url:
      defaultZone: http://localhost:8761/eureka/
  instance:
    hostname: localhost
 
resilience4j:
  circuitbreaker:
    configs:
      default:
        sliding-window-size: 10
        minimum-number-of-calls: 5
        failure-rate-threshold: 50
        wait-duration-in-open-state: 10s
        permitted-number-of-calls-in-half-open-state: 3
        automatic-transition-from-open-to-half-open-enabled: true
  timelimiter:
    configs:
      default:
        timeout-duration: 3s
```

4. Commit y push a `main`.

**Tabla 4**

Propiedades de OpenFeign y Resilience4j

| Propiedad | Qué controla |
|---|---|
| spring.cloud.openfeign.circuitbreaker.enabled | Envuelve cada llamada Feign en un Circuit Breaker y activa el fallback |
| failure-rate-threshold: 50 | Abre el circuito si falla el 50 % de las llamadas |
| minimum-number-of-calls: 5 | Llamadas mínimas antes de calcular el porcentaje |
| wait-duration-in-open-state: 10s | Tiempo con el circuito abierto antes de volver a probar |
| timeout-duration: 3s | Tiempo máximo de espera por llamada (por defecto es 1 s) |

Nota. Adaptado de Spring (s.f.-a, s.f.-b).

## Parte B. ms-producto-service: código

1. Estructura de paquetes:

```text
com.ejemplo.msproducto
├── controller/ProductoController.java
├── dto/Categoria.java
├── entity/Producto.java
├── feign/CategoriaFeign.java
├── feign/CategoriaFeignFallback.java
├── repository/ProductoRepository.java
├── service/ProductoService.java
├── service/impl/ProductoServiceImpl.java
└── MsProductoServiceApplication.java
```

2. Clase principal: agregar `@EnableFeignClients`.

```java
package com.ejemplo.msproducto;
 
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
 
@SpringBootApplication
@EnableFeignClients
@OpenAPIDefinition(info = @Info(title = "API Producto", version = "1.0",
        description = "Microservicio de producto"))
public class MsProductoServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(MsProductoServiceApplication.class, args);
    }
}
```

3. DTO (lo que devuelve ms-catalogo-service; no es entidad):

```java
package com.ejemplo.msproducto.dto;
 
import lombok.Data;
 
@Data
public class Categoria {
    private Integer id;
    private String nombre;
}
```

4. Entity:

```java
package com.ejemplo.msproducto.entity;
 
import com.ejemplo.msproducto.dto.Categoria;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Transient;
import lombok.Data;
 
@Entity
@Data
public class Producto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String nombre;
    private Double precio;
    private Integer categoriaId;
 
    @Transient
    private Categoria categoria;
}
```

5. Feign client (el nombre es el `spring.application.name` registrado en Eureka):

```java
package com.ejemplo.msproducto.feign;
 
import com.ejemplo.msproducto.dto.Categoria;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
 
@FeignClient(name = "ms-catalogo-service", path = "/categoria",
        fallback = CategoriaFeignFallback.class)
public interface CategoriaFeign {
 
    @GetMapping("/{id}")
    Categoria buscarPorId(@PathVariable("id") Integer id);
}
```

6. Fallback (respuesta cuando el catálogo falla o el circuito está abierto):

```java
package com.ejemplo.msproducto.feign;
 
import com.ejemplo.msproducto.dto.Categoria;
import org.springframework.stereotype.Component;
 
@Component
public class CategoriaFeignFallback implements CategoriaFeign {
 
    @Override
    public Categoria buscarPorId(Integer id) {
        Categoria categoria = new Categoria();
        categoria.setId(id);
        categoria.setNombre("Servicio no disponible");
        return categoria;
    }
}
```

7. Repository:

```java
package com.ejemplo.msproducto.repository;
 
import com.ejemplo.msproducto.entity.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
 
public interface ProductoRepository extends JpaRepository<Producto, Integer> {
}
```

8. Service (interfaz):

```java
package com.ejemplo.msproducto.service;
 
import com.ejemplo.msproducto.entity.Producto;
import java.util.List;
import java.util.Optional;
 
public interface ProductoService {
    List<Producto> listar();
    Optional<Producto> buscarPorId(Integer id);
    Producto guardar(Producto producto);
    Producto actualizar(Integer id, Producto producto);
    void eliminar(Integer id);
}
```

9. Service (implementación con la llamada Feign):

```java
package com.ejemplo.msproducto.service.impl;
 
import com.ejemplo.msproducto.entity.Producto;
import com.ejemplo.msproducto.feign.CategoriaFeign;
import com.ejemplo.msproducto.repository.ProductoRepository;
import com.ejemplo.msproducto.service.ProductoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;
 
@Service
@RequiredArgsConstructor
public class ProductoServiceImpl implements ProductoService {
 
    private final ProductoRepository productoRepository;
    private final CategoriaFeign categoriaFeign;
 
    @Override
    public List<Producto> listar() {
        List<Producto> productos = productoRepository.findAll();
        productos.forEach(p ->
                p.setCategoria(categoriaFeign.buscarPorId(p.getCategoriaId())));
        return productos;
    }
 
    @Override
    public Optional<Producto> buscarPorId(Integer id) {
        return productoRepository.findById(id).map(p -> {
            p.setCategoria(categoriaFeign.buscarPorId(p.getCategoriaId()));
            return p;
        });
    }
 
    @Override
    public Producto guardar(Producto producto) {
        return productoRepository.save(producto);
    }
 
    @Override
    public Producto actualizar(Integer id, Producto producto) {
        producto.setId(id);
        return productoRepository.save(producto);
    }
 
    @Override
    public void eliminar(Integer id) {
        productoRepository.deleteById(id);
    }
}
```

10. Controller:

```java
package com.ejemplo.msproducto.controller;
 
import com.ejemplo.msproducto.entity.Producto;
import com.ejemplo.msproducto.service.ProductoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
 
@RestController
@RequestMapping("/producto")
@RequiredArgsConstructor
public class ProductoController {
 
    private final ProductoService productoService;
 
    @GetMapping
    public ResponseEntity<List<Producto>> listar() {
        return ResponseEntity.ok(productoService.listar());
    }
 
    @GetMapping("/{id}")
    public ResponseEntity<Producto> buscar(@PathVariable Integer id) {
        return productoService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
 
    @PostMapping
    public ResponseEntity<Producto> guardar(@RequestBody Producto producto) {
        return ResponseEntity.ok(productoService.guardar(producto));
    }
 
    @PutMapping("/{id}")
    public ResponseEntity<Producto> actualizar(@PathVariable Integer id,
                                               @RequestBody Producto producto) {
        return ResponseEntity.ok(productoService.actualizar(id, producto));
    }
 
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        productoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
```

## Parte C. Gateway y segunda instancia del catálogo

1. En GitHub, en `config-data/ms-gateway-server-development.yml`, agregar la ruta de producto debajo de la de catálogo:

```yaml
          routes:
            - id: ms-catalogo-service
              uri: lb://ms-catalogo-service
              predicates:
                - Path=/categoria/**
            - id: ms-producto-service
              uri: lb://ms-producto-service
              predicates:
                - Path=/producto/**
```

2. En GitHub, en `config-data/ms-catalogo-service-development.yml`, cambiar el puerto fijo por una variable:

```yaml
server:
  port: ${PORT:8081}
```

3. Commit y push a `main`.

4. En ms-catalogo-service, `CategoriaController`: registrar en consola qué instancia atiende (agregar `@Slf4j`, el campo `puerto` y la línea `log.info`):

```java
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
 
@Slf4j
@RestController
@RequestMapping("/categoria")
@RequiredArgsConstructor
public class CategoriaController {
 
    private final CategoriaService categoriaService;
 
    @Value("${server.port}")
    private String puerto;
 
    @GetMapping("/{id}")
    public ResponseEntity<Categoria> buscar(@PathVariable Integer id) {
        log.info("Categoria {} atendida por la instancia del puerto {}", id, puerto);
        return categoriaService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
 
    // ... los demás métodos quedan igual
}
```

5. Crear la segunda instancia en IntelliJ:

**Tabla 5**

Configuración de la segunda instancia en IntelliJ

| Paso | Dónde |
|---|---|
| Abrir la configuración | Run → Edit Configurations → MsCatalogoServiceApplication |
| Permitir varias instancias | Modify options → Allow multiple instances |
| Duplicar la configuración | Botón Copy Configuration, nombre MsCatalogo-8082 |
| Cambiar el puerto | En la copia: Environment variables → PORT=8082 |

6. La instancia original sigue en 8081 (no tiene la variable `PORT`); la copia arranca en 8082. Las dos se registran en Eureka con el mismo nombre.

## Parte D. Ejecutar y probar

1. Levantar en este orden: PostgreSQL y MySQL → ms-config-server → ms-eureka-server → ms-catalogo-service (8081) → ms-producto-service → ms-gateway-server.

2. En `http://localhost:8761` verificar que aparecen `MS-CATALOGO-SERVICE`, `MS-PRODUCTO-SERVICE` y `MS-GATEWAY-SERVER`.

### Prueba 1: OpenFeign

3. Crear una categoría (si no existe): `POST http://localhost:8080/categoria`

```json
{
  "nombre": "Línea blanca"
}
```

4. Crear un producto: `POST http://localhost:8080/producto`

```json
{
  "nombre": "Refrigeradora",
  "precio": 1800.0,
  "categoriaId": 1
}
```

5. Consultar `GET http://localhost:8080/producto/1`. La respuesta trae la categoría obtenida por Feign:

```json
{
  "id": 1,
  "nombre": "Refrigeradora",
  "precio": 1800.0,
  "categoriaId": 1,
  "categoria": {
    "id": 1,
    "nombre": "Línea blanca"
  }
}
```

### Prueba 2: Circuit Breaker

6. Detener ms-catalogo-service.

7. Repetir `GET http://localhost:8080/producto/1`. Responde 200 con el fallback:

```json
"categoria": {
  "id": 1,
  "nombre": "Servicio no disponible"
}
```

8. Enviar la petición 5 o más veces: el circuito se abre y responde el fallback de inmediato, sin esperar al catálogo.

9. Volver a levantar ms-catalogo-service, esperar unos 30 segundos (registro en Eureka) y los 10 s del estado abierto: la categoría real vuelve a aparecer.

### Prueba 3: LoadBalancer

10. Levantar la segunda instancia `MsCatalogo-8082` y verificar en Eureka que `MS-CATALOGO-SERVICE` muestra 2 instancias (8081 y 8082).

11. Enviar varias veces `GET http://localhost:8080/producto/1`.

12. Revisar la consola de cada instancia del catálogo: los mensajes `atendida por la instancia del puerto 8081` y `...8082` se alternan (round robin).

13. Detener una de las dos instancias: las peticiones siguen respondiendo con la instancia que queda.

### Errores frecuentes

**Tabla 6**

Errores frecuentes y su solución

| Error | Solución |
|---|---|
| No Feign Client for loadBalancing defined | Falta spring-cloud-starter-loadbalancer en el pom de producto |
| No qualifying bean of type CategoriaFeign | Falta @EnableFeignClients en la clase principal |
| El fallback nunca se ejecuta y sale error 500 | Falta spring.cloud.openfeign.circuitbreaker.enabled: true en el yml de Git |
| Siempre responde el fallback aunque el catálogo está arriba | El nombre en @FeignClient no coincide con spring.application.name, o el catálogo aún no se registra en Eureka |
| Public Key Retrieval is not allowed | Agregar allowPublicKeyRetrieval=true a la URL de MySQL |
| Access denied for user 'root' | Usuario o clave de MySQL en el yml de Git |
| Siempre responde la misma instancia | La copia no tiene PORT=8082, falta Allow multiple instances, o Eureka aún no actualiza (esperar 30 s) |
| Port 8081 was already in use | La segunda instancia se lanzó sin la variable PORT |

## Referencias

Spring. (s.f.-a). Spring Cloud OpenFeign features (Documentación de Spring Cloud OpenFeign 5.0). [https://docs.spring.io/spring-cloud-openfeign/reference/5.0/spring-cloud-openfeign.html](https://docs.spring.io/spring-cloud-openfeign/reference/5.0/spring-cloud-openfeign.html)

Spring. (s.f.-b). Spring Cloud Circuit Breaker (Documentación de Spring Cloud Commons 5.0). [https://docs.spring.io/spring-cloud-commons/reference/5.0/spring-cloud-circuitbreaker.html](https://docs.spring.io/spring-cloud-commons/reference/5.0/spring-cloud-circuitbreaker.html)

Spring. (2026, 23 de octubre). Spring Cloud 2025.1.4 has been released [Entrada de blog]. [https://spring.io/blog/2026/10/23/spring-cloud-2025-1-4-has-been-released](https://spring.io/blog/2026/10/23/spring-cloud-2025-1-4-has-been-released)

> Nota: las figuras del documento original no se incluyen en esta versión en Markdown.
