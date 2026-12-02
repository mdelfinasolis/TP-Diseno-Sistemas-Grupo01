package ar.edu.utn.frsf.gestionevaluaciones;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada de la API REST de Gestión de Evaluaciones.
 * Se ejecuta con {@code mvnw spring-boot:run}; el frontend Next.js la consume en /api.
 */
@SpringBootApplication
@OpenAPIDefinition(info = @Info(title = "Gestión de Evaluaciones - API REST", version = "1.0.0",
        description = "TP Desarrollo de Software 2026 - Grupo 01"))
public class GestionEvaluacionesApplication {

    public static void main(String[] args) {
        SpringApplication.run(GestionEvaluacionesApplication.class, args);
    }
}
