package ar.edu.utn.frsf.gestionevaluaciones.controller;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.BeanProperty;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.Module;
import com.fasterxml.jackson.databind.deser.ContextualDeserializer;
import com.fasterxml.jackson.databind.module.SimpleModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.InitBinder;

import java.beans.PropertyEditorSupport;
import java.io.IOException;
import java.util.Locale;
import java.util.Set;

/**
 * Requerimiento especial de los CU: el ingreso de datos literales es SIEMPRE en mayúsculas.
 * El frontend ya los muestra en mayúsculas; aquí se normalizan en el servidor los textos recibidos
 * en JSON y en parámetros. La contraseña del consultor se respeta tal cual.
 */
@Configuration
@ControllerAdvice
public class ConversionMayusculas {

    /** Campos que no se convierten (distinguen mayúsculas de minúsculas). */
    private static final Set<String> CAMPOS_EXCLUIDOS = Set.of("contrasena");

    @Bean
    public Module moduloMayusculas() {
        SimpleModule modulo = new SimpleModule("mayusculas");
        modulo.addDeserializer(String.class, new DeserializadorMayusculas(true));
        return modulo;
    }

    /** Parámetros de búsqueda (query string). */
    @InitBinder
    public void convertirParametros(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new PropertyEditorSupport() {
            @Override
            public void setAsText(String texto) {
                setValue(normalizar(texto));
            }
        });
    }

    static String normalizar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim().toUpperCase(Locale.ROOT);
    }

    /** Convierte a mayúsculas salvo en los campos excluidos. */
    static final class DeserializadorMayusculas extends JsonDeserializer<String> implements ContextualDeserializer {

        private final boolean convertir;

        DeserializadorMayusculas(boolean convertir) {
            this.convertir = convertir;
        }

        @Override
        public String deserialize(JsonParser parser, DeserializationContext contexto) throws IOException {
            String texto = parser.getValueAsString();
            if (texto == null) {
                return null;
            }
            return convertir ? normalizar(texto) : texto;
        }

        @Override
        public JsonDeserializer<?> createContextual(DeserializationContext contexto, BeanProperty propiedad) {
            boolean excluido = propiedad != null && CAMPOS_EXCLUIDOS.contains(propiedad.getName());
            return new DeserializadorMayusculas(!excluido);
        }
    }
}
