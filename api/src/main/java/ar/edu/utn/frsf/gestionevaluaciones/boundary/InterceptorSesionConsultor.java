package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import com.fasterxml.jackson.databind.ObjectMapper;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Los servicios del consultor solo se pueden usar con la sesión iniciada en CU001.
 * Sin sesión se responde 401 y el frontend vuelve a la pantalla de autenticación.
 */
@Component
public class InterceptorSesionConsultor implements HandlerInterceptor {

    static final String MENSAJE_SIN_SESION = "Debe iniciar sesión como consultor.";

    private final ObjectMapper objectMapper;

    public InterceptorSesionConsultor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if ("OPTIONS".equals(request.getMethod()) || SesionConsultor.obtener(request).isPresent()) {
            return true;
        }
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        MensajeSalidaDTO mensaje = new MensajeSalidaDTO(MensajeSalidaDTO.ERROR, "Sesión no iniciada",
                MENSAJE_SIN_SESION, List.of(MENSAJE_SIN_SESION));
        objectMapper.writeValue(response.getOutputStream(), mensaje);
        return false;
    }
}
