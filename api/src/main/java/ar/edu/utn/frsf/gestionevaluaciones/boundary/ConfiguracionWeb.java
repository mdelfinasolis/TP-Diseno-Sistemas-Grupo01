package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Protege con la sesión del consultor todos los servicios de la API salvo la autenticación (CU001)
 * y el cuestionario del candidato (CU026), que tiene su propio control.
 */
@Configuration
public class ConfiguracionWeb implements WebMvcConfigurer {

    private final InterceptorSesionConsultor interceptorSesionConsultor;

    public ConfiguracionWeb(InterceptorSesionConsultor interceptorSesionConsultor) {
        this.interceptorSesionConsultor = interceptorSesionConsultor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptorSesionConsultor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/autenticacion/**", "/api/cuestionario/**");
    }
}
