package ar.edu.utn.frsf.gestionevaluaciones.controller;

import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.LoginConsultorEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.SesionConsultorDTO;
import ar.edu.utn.frsf.gestionevaluaciones.gestor.GestorConsultores;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Peticiones de la API sobre Consultor: sesión del consultor (CU001, pasos 4 a 6). */
@RestController
@RequestMapping("/api/consultores")
public class ConsultorController {

    static final String MENSAJE_CONSULTOR_INVALIDO = "El usuario o la contraseña no son válidos";
    /** Atributo de sesión con el consultor autenticado (lo verifica InterceptorSesionConsultor). */
    static final String SESION_CONSULTOR = "consultor";

    private final GestorConsultores gestorConsultores;

    public ConsultorController(GestorConsultores gestorConsultores) {
        this.gestorConsultores = gestorConsultores;
    }

    /** POST /api/consultores/sesion: valida usuario y contraseña en el LDAP e inicia la sesión. */
    @PostMapping("/sesion")
    public ResponseEntity<?> iniciarSesion(@RequestBody LoginConsultorEntradaDTO datos, HttpServletRequest request) {
        SesionConsultorDTO sesion = gestorConsultores.autenticarConsultor(datos);
        if (!sesion.isValido()) {
            // 5.A: el frontend muestra el mensaje y deja los campos en blanco
            return ManejadorErrores.error(HttpStatus.UNAUTHORIZED, "Datos inválidos", MENSAJE_CONSULTOR_INVALIDO);
        }
        HttpSession session = request.getSession(true);
        request.changeSessionId(); // nuevo identificador de sesión al autenticarse
        session.removeAttribute(CandidatoController.SESION_CANDIDATO);
        session.removeAttribute(CuestionarioController.SESION_CLAVE);
        session.setAttribute(SESION_CONSULTOR, sesion);
        return ResponseEntity.ok(sesion);
    }

    /** GET /api/consultores/sesion: consultor logueado (lo usa el frontend para mostrar su nombre). */
    @GetMapping("/sesion")
    public ResponseEntity<?> obtenerSesion(HttpServletRequest request) {
        SesionConsultorDTO sesion = InterceptorSesionConsultor.consultor(request);
        if (sesion == null) {
            return ManejadorErrores.error(HttpStatus.UNAUTHORIZED, "Sesión no iniciada", "Debe ingresar como usuario consultor.");
        }
        return ResponseEntity.ok(sesion);
    }

    /** DELETE /api/consultores/sesion: cerrar sesión. */
    @DeleteMapping("/sesion")
    public ResponseEntity<MensajeSalidaDTO> cerrarSesion(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.noContent().build();
    }
}
