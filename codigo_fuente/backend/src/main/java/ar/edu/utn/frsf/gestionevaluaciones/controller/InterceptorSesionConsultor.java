package ar.edu.utn.frsf.gestionevaluaciones.controller;

import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.SesionConsultorDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Los endpoints del consultor (CU020, CU021, CU025, CU028) solo responden con la sesión de consultor
 * iniciada en CU001; si no la hay, devuelven 401 y el frontend vuelve a la pantalla de ingreso.
 */
@Component
public class InterceptorSesionConsultor implements HandlerInterceptor {

    private final ObjectMapper objectMapper;

    public InterceptorSesionConsultor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if (HttpMethod.OPTIONS.matches(request.getMethod()) || consultor(request) != null) {
            return true;
        }
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        MensajeSalidaDTO mensaje = new MensajeSalidaDTO(MensajeSalidaDTO.ERROR, "Sesión no iniciada",
                "Debe ingresar como usuario consultor.", List.of("Debe ingresar como usuario consultor."));
        objectMapper.writeValue(response.getWriter(), mensaje);
        return false;
    }

    static SesionConsultorDTO consultor(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object valor = session == null ? null : session.getAttribute(ConsultorController.SESION_CONSULTOR);
        return valor instanceof SesionConsultorDTO sesion && sesion.isValido() ? sesion : null;
    }
}
