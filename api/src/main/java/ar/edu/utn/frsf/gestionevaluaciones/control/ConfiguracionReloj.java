package ar.edu.utn.frsf.gestionevaluaciones.control;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** Reloj del sistema (en los tests unitarios se reemplaza por uno fijo). */
@Configuration
public class ConfiguracionReloj {

    @Bean
    public Clock reloj() {
        return Clock.systemDefaultZone();
    }
}
