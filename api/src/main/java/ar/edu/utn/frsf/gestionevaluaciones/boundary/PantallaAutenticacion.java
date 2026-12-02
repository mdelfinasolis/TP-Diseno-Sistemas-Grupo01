package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import ar.edu.utn.frsf.gestionevaluaciones.control.GestorAutenticacion;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.LoginCandidatoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.LoginConsultorEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.SesionConsultorDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;

/**
 * CU001 - Autenticar usuario. El consultor se valida contra el LDAP y queda en la sesión HTTP;
 * el candidato se valida con su documento y la clave de un cuestionario ACTIVO o EN_PROCESO
 * y luego se invoca CU026 (PantallaCompletarCuestionario).
 */
@RestController
@RequestMapping("/api/autenticacion")
@Tag(name = "CU001 - Autenticar usuario")
public class PantallaAutenticacion {

    static final String MENSAJE_CONSULTOR_INVALIDO = "El usuario o la contraseña no son válidos";
    static final String MENSAJE_CANDIDATO_INVALIDO =
            "Los datos ingresados no son válidos o no existe un cuestionario para el Candidato";
    /** Marca que el candidato fue autenticado por CU001 antes de invocar CU026. */
    static final String CANDIDATO_AUTENTICADO = "cu001.candidatoAutenticado";

    private final GestorAutenticacion gestorAutenticacion;

    public PantallaAutenticacion(GestorAutenticacion gestorAutenticacion) {
        this.gestorAutenticacion = gestorAutenticacion;
    }

    /** Pasos 4 a 6: el consultor ingresa usuario y contraseña. */
    @PostMapping("/consultor")
    @Operation(summary = "Inicia la sesión del consultor validando usuario y contraseña contra el LDAP")
    public ResponseEntity<?> ingresarCredenciales(@RequestBody LoginConsultorEntradaDTO datos,
                                                  HttpServletRequest request) {
        SesionConsultorDTO sesion = gestorAutenticacion.autenticarConsultor(datos);
        if (!sesion.isValido()) {
            return ManejadorErrores.error(HttpStatus.UNAUTHORIZED, "Autenticación fallida", MENSAJE_CONSULTOR_INVALIDO);
        }
        iniciarSesion(sesion, nuevaSesion(request));
        return ResponseEntity.ok(sesion);
    }

    /** Consultor de la sesión actual (el frontend lo usa para mostrar el nombre y proteger las pantallas). */
    @GetMapping("/sesion")
    @Operation(summary = "Devuelve el consultor con la sesión iniciada, o 401")
    public ResponseEntity<?> obtenerSesion(HttpServletRequest request) {
        return SesionConsultor.obtener(request)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ManejadorErrores.error(HttpStatus.UNAUTHORIZED, "Sesión no iniciada",
                        InterceptorSesionConsultor.MENSAJE_SIN_SESION));
    }

    /** 3.A: el candidato ingresa tipo y número de documento y la clave del cuestionario. */
    @PostMapping("/candidato")
    @Operation(summary = "Valida al candidato; si es válido, habilita CU026 en la sesión")
    public ResponseEntity<MensajeSalidaDTO> ingresarCredenciales(@RequestBody LoginCandidatoEntradaDTO datos,
                                                                 HttpServletRequest request) {
        if (!gestorAutenticacion.autenticarCandidato(datos)) {
            return ManejadorErrores.error(HttpStatus.UNAUTHORIZED, "Autenticación fallida", MENSAJE_CANDIDATO_INVALIDO);
        }
        // 3.A.3: se invoca CU026 con los mismos datos
        nuevaSesion(request).setAttribute(CANDIDATO_AUTENTICADO, datos);
        return ResponseEntity.ok(new MensajeSalidaDTO(MensajeSalidaDTO.EXITO, "Candidato autenticado", null, null));
    }

    /** Cierra la sesión (consultor o candidato). */
    @PostMapping("/cerrar-sesion")
    @Operation(summary = "Cierra la sesión")
    public ResponseEntity<Void> cerrarSesion(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.noContent().build();
    }

    /**
     * Sesión limpia para el usuario que se autenticó: si ya había una, se le cambia el identificador
     * (evita la fijación de sesión) y se le quitan los datos anteriores.
     */
    private static HttpSession nuevaSesion(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return request.getSession(true);
        }
        request.changeSessionId();
        Collections.list(session.getAttributeNames()).forEach(session::removeAttribute);
        return session;
    }

    /** Guarda el consultor autenticado en la sesión. */
    public void iniciarSesion(SesionConsultorDTO sesion, HttpSession session) {
        session.setAttribute(SesionConsultor.ATRIBUTO, sesion);
    }
}
