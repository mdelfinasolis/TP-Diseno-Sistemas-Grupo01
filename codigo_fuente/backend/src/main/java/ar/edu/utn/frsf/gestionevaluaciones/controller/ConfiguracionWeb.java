package ar.edu.utn.frsf.gestionevaluaciones.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuración de la API REST: control de sesión del consultor y CORS para el frontend.
 * El frontend (Next.js) es una aplicación separada; en desarrollo reenvía /api a este backend, pero
 * igualmente se habilita su origen por si se lo configura para llamar a la API directamente.
 */
@Configuration
public class ConfiguracionWeb implements WebMvcConfigurer {

    private final InterceptorSesionConsultor interceptorSesionConsultor;

    @Value("${app.frontend.origen:http://localhost:3000}")
    private String origenFrontend;

    public ConfiguracionWeb(InterceptorSesionConsultor interceptorSesionConsultor) {
        this.interceptorSesionConsultor = interceptorSesionConsultor;
    }

    /** Toda la API exige sesión de consultor, salvo el ingreso (CU001) y el cuestionario del candidato (CU026). */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptorSesionConsultor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/consultores/sesion",
                        "/api/candidatos/autenticacion",
                        "/api/cuestionarios/ingreso",
                        "/api/cuestionarios/en-curso",
                        "/api/cuestionarios/en-curso/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(origenFrontend)
                .allowedMethods("GET", "POST", "PUT", "DELETE")
                .allowCredentials(true);
    }
}
