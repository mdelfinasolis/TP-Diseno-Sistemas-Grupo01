package ar.edu.utn.frsf.gestionevaluaciones;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada de la API REST de Gestión de Evaluaciones.
 * Se ejecuta con {@code mvnw spring-boot:run}; el frontend Next.js la consume en /api.
 */
@SpringBootApplication
public class GestionEvaluacionesApplication {

    public static void main(String[] args) {
        SpringApplication.run(GestionEvaluacionesApplication.class, args);
    }
}
