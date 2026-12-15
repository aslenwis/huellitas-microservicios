# Guía práctica 2: Registro y descubrimiento con Eureka Server y Gateway Server

Mtro. Noe Wilber Tipo Mamani

Escuela Profesional de Ingeniería de Software y Sistemas, Universidad Nacional de Juliaca

12 de noviembre de 2026

## Paso 0. Arquitectura, versiones y creación de proyectos

Requisito: tener terminada la Guía 1 (ms-config-server y ms-catalogo-service funcionando).

**Figura 1**

Arquitectura de microservicios con Config Server, Eureka Server y Gateway Server

Nota. El Gateway consulta a Eureka dónde está ms-catalogo-service y le reenvía la petición; todos los servicios leen su configuración del Config Server.

**Tabla 1**

Componentes y puertos

| Componente | Puerto | Rol |
|---|---|---|
| ms-config-server | 7070 | Configuración centralizada (Guía 1) |
| ms-eureka-server | 8761 | Registro y descubrimiento de servicios |
| ms-catalogo-service | 8081 | CRUD de Categoría, se registra en Eureka |
| ms-gateway-server | 8080 | Único punto de entrada, enruta con lb:// |
| PostgreSQL | 5432 | Base de datos ms_catalogo |

Versiones: las mismas de la Guía 1 (Java 17, Spring Boot 4.1.2, Spring Cloud 2025.1.4). Eureka y Gateway no llevan versión en el `pom.xml`: las gestiona el BOM de Spring Cloud (Spring, 2026).

Crear en [start.spring.io](https://start.spring.io) con Maven, Java, Boot 4.1.2, Group `com.ejemplo`, Jar, YAML y Java 17:

**Tabla 2**

Datos de los proyectos nuevos

| Proyecto | Package name | Dependencias en Initializr |
|---|---|---|
| ms-eureka-server | com.ejemplo.mseurekaserver | Eureka Server, Config Client |
| ms-gateway-server | com.ejemplo.msgatewayserver | Reactive Gateway, Eureka Discovery Client, Config Client |

**Tabla 3**

Starters de cada dependencia

| Dependencia en Initializr | Starter / artefacto |
|---|---|
| Eureka Server | spring-cloud-starter-netflix-eureka-server |
| Eureka Discovery Client | spring-cloud-starter-netflix-eureka-client |
| Reactive Gateway | spring-cloud-starter-gateway-server-webflux |
| Config Client | spring-cloud-starter-config |

En el Gateway no se agrega Spring Web: usa WebFlux (Netty), no Tomcat.

## Parte A. ms-eureka-server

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
    <artifactId>ms-eureka-server</artifactId>
    <version>0.0.1-SNAPSHOT</version>
    <name>ms-eureka-server</name>
    <description>ms-eureka-server</description>
 
    <properties>
        <java.version>17</java.version>
        <spring-cloud.version>2025.1.4</spring-cloud.version>
    </properties>
 
    <dependencies>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-netflix-eureka-server</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-config</artifactId>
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
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
 
</project>
```

2. Clase principal: agregar `@EnableEurekaServer`.

```java
package com.ejemplo.mseurekaserver;
 
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;
 
@SpringBootApplication
@EnableEurekaServer
public class MsEurekaServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(MsEurekaServerApplication.class, args);
    }
}
```

3. `src/main/resources/application.yml` (local):

```yaml
spring:
  application:
    name: ms-eureka-server
  profiles:
    active: development
  config:
    import: optional:configserver:http://root:123456@localhost:7070
```

4. En GitHub, crear `config-data/ms-eureka-server-development.yml`:

```yaml
server:
  port: 8761
 
eureka:
  instance:
    hostname: localhost
  client:
    register-with-eureka: false
    fetch-registry: false
    service-url:
      defaultZone: http://${eureka.instance.hostname}:${server.port}/eureka/
```

5. Commit y push a `main`.

## Parte B. Registrar ms-catalogo-service en Eureka

1. En el `pom.xml` de ms-catalogo-service, agregar dentro de `<``dependencies``>`:

```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
</dependency>
```

2. Recargar Maven (Reload All Maven Projects).

3. En GitHub, agregar al final de `config``-data/ms-catalogo-``service``-``development.yml`:

```yaml
eureka:
  client:
    service-url:
      defaultZone: http://localhost:8761/eureka/
  instance:
    hostname: localhost
```

4. Commit y push a `main`.

5. No se cambia ninguna clase: con la dependencia y el `defaultZone`, el servicio se registra solo con su `spring.application.name`.

## Parte C. ms-gateway-server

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
    <artifactId>ms-gateway-server</artifactId>
    <version>0.0.1-SNAPSHOT</version>
    <name>ms-gateway-server</name>
    <description>ms-gateway-server</description>
 
    <properties>
        <java.version>17</java.version>
        <spring-cloud.version>2025.1.4</spring-cloud.version>
    </properties>
 
    <dependencies>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-gateway-server-webflux</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-config</artifactId>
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
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
 
</project>
```

2. La clase principal queda como la genera el Initializr (no lleva anotaciones extra).

3. `src/main/resources/application.yml` (local):

```yaml
spring:
  application:
    name: ms-gateway-server
  profiles:
    active: development
  config:
    import: optional:configserver:http://root:123456@localhost:7070
```

4. En GitHub, crear `config-data/ms-gateway-server-development.yml`. En Spring Cloud 2025.x las rutas van bajo `spring.cloud.gateway.server.webflux`; el prefijo antiguo `spring.cloud.gateway.routes` ya no funciona (Spring Cloud, s.f.; stevenpg.com, s.f.):

```yaml
server:
  port: 8080
 
eureka:
  client:
    service-url:
      defaultZone: http://localhost:8761/eureka/
  instance:
    hostname: localhost
 
spring:
  cloud:
    gateway:
      server:
        webflux:
          discovery:
            locator:
              enabled: true
              lower-case-service-id: true
          routes:
            - id: ms-catalogo-service
              uri: lb://ms-catalogo-service
              predicates:
                - Path=/categoria/**
```

5. Commit y push a `main`.

**Tabla 4**

Resultado esperado de las rutas

| Petición al Gateway | Llega a |
|---|---|
| http://localhost:8080/categoria | ms-catalogo-service /categoria (ruta declarada) |
| http://localhost:8080/ms-catalogo-service/categoria | ms-catalogo-service /categoria (discovery locator) |

## Parte D. Ejecutar y probar

1. Levantar en este orden: PostgreSQL → ms-config-server → ms-eureka-server → ms-catalogo-service → ms-gateway-server.

2. Verificar la configuración de los nuevos servicios en Postman (GET, Authorization → Basic Auth, `root` / `123456`):

```yaml
http://localhost:7070/ms-eureka-server/development
http://localhost:7070/ms-gateway-server/development
```

3. Abrir el panel de Eureka y verificar que en Instances currently registered with Eureka aparecen `MS-CATALOGO-SERVICE` y `MS-GATEWAY-SERVER` (puede tardar unos 30 segundos):

```yaml
http://localhost:8761
```

4. Probar en Postman a través del Gateway, `POST` con Body → raw → JSON:

```yaml
http://localhost:8080/categoria
{
  "nombre": "Línea blanca"
}
```

5. Probar `GET http://localhost:8080/categoria` y `GET http://localhost:8080/categoria/1`.

6. Probar la ruta automática del discovery locator:

```yaml
http://localhost:8080/ms-catalogo-service/categoria
```

7. Verificar la consola del Gateway: no debe aparecer ningún error de ruta; la respuesta debe ser la misma que llamando directo a `http://localhost:8081/categoria`.

### Errores frecuentes

**Tabla 5**

Errores frecuentes y su solución

| Error | Solución |
|---|---|
| Eureka arranca en el puerto 8080 | Falta ms-eureka-server-development.yml en config-data o el Config Server no estaba levantado |
| ms-catalogo-service no aparece en Eureka | Falta la dependencia spring-cloud-starter-netflix-eureka-client o el defaultZone está mal escrito |
| 404 en http://localhost:8080/categoria | Rutas escritas con el prefijo antiguo spring.cloud.gateway.routes; usar spring.cloud.gateway.server.webflux.routes |
| 503 Service Unavailable en el Gateway | El servicio aún no se registra (esperar 30 s) o el nombre en lb:// no coincide con spring.application.name |
| El Gateway no arranca por Spring MVC en el classpath | Se agregó Spring Web al Gateway; quitar spring-boot-starter-webmvc |
| El Gateway y el catálogo chocan en el puerto | Revisar server.port en cada yml de Git (8080 y 8081) |

## Referencias

Spring. (2026, 23 de octubre). Spring Cloud 2025.1.4 has been released [Entrada de blog]. [https://spring.io/blog/2026/10/23/spring-cloud-2025-1-4-has-been-released](https://spring.io/blog/2026/10/23/spring-cloud-2025-1-4-has-been-released)

Spring Cloud. (s.f.). Spring Cloud 2025.0 release notes [Wiki]. GitHub. [https://github.com/spring-cloud/spring-cloud-release/wiki/Spring-Cloud-2025.0-Release-Notes](https://github.com/spring-cloud/spring-cloud-release/wiki/Spring-Cloud-2025.0-Release-Notes)

stevenpg.com. (s.f.). Ultimate guide: Spring Cloud Gateway. [https://stevenpg.com/posts/ultimate-guide-spring-cloud-gateway/](https://stevenpg.com/posts/ultimate-guide-spring-cloud-gateway/)

> Nota: las figuras del documento original no se incluyen en esta versión en Markdown.
