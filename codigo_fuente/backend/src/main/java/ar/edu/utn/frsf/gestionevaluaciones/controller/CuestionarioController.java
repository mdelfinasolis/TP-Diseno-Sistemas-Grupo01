package ar.edu.utn.frsf.gestionevaluaciones.controller;

import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.GuardarBloqueCuestionarioEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.LoginCandidatoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.SeleccionCandidatosEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.BloqueCuestionarioDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CandidatoClaveDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CandidatoEvaluadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CuestionarioSalidaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.InstruccionesCuestionarioDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.ESTADOCUESTIONARIO;
import ar.edu.utn.frsf.gestionevaluaciones.gestor.GestorCuestionarios;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Peticiones de la API sobre Cuestionario.
 * Consultor (CU025): cuestionarios activos de los candidatos (6.A) y claves de ingreso (paso 11).
 * Candidato (CU026): ingreso, instrucciones, inicio y bloques del cuestionario en curso. La clave del
 * cuestionario en curso queda en la sesión del candidato; no viaja en la URL.
 */
@RestController
@RequestMapping("/api/cuestionarios")
public class CuestionarioController {

    static final String SESION_CLAVE = "cuestionario.clave";

    private final GestorCuestionarios gestorCuestionarios;

    public CuestionarioController(GestorCuestionarios gestorCuestionarios) {
        this.gestorCuestionarios = gestorCuestionarios;
    }

    // =====================================================================
    // CU025 (consultor)
    // =====================================================================

    /** GET /api/cuestionarios/activos?nrosCandidatos=5,8: candidatos con un cuestionario ACTIVO o EN_PROCESO. */
    @GetMapping("/activos")
    public List<CandidatoEvaluadoDTO> verificarCuestionariosActivos(@RequestParam List<Integer> nrosCandidatos) {
        return gestorCuestionarios.verificarCuestionariosActivos(nrosCandidatos);
    }

    /** POST /api/cuestionarios/claves: una clave de ingreso única para cada candidato a evaluar. */
    @PostMapping("/claves")
    public List<CandidatoClaveDTO> generarClaves(@RequestBody SeleccionCandidatosEntradaDTO datos) {
        if (datos.getNrosCandidatos().isEmpty()) {
            throw new IllegalArgumentException("Se debe seleccionar al menos un candidato.");
        }
        return gestorCuestionarios.generarClaves(datos.getNrosCandidatos());
    }

    // =====================================================================
    // CU026 (candidato)
    // =====================================================================

    /**
     * POST /api/cuestionarios/ingreso: CU001 3.A.3 invoca CU026 con los datos del candidato autenticado.
     * Registra el acceso y controla los vencimientos; si el cuestionario sigue vigente queda en la sesión.
     */
    @PostMapping("/ingreso")
    public ResponseEntity<CuestionarioSalidaDTO> ingresar(HttpSession session) {
        Object datos = session.getAttribute(CandidatoController.SESION_CANDIDATO);
        if (!(datos instanceof LoginCandidatoEntradaDTO login)) {
            // A CU026 solo se llega desde CU001
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(CuestionarioSalidaDTO.invalido(GestorCuestionarios.MENSAJE_DATOS_INVALIDOS));
        }
        CuestionarioSalidaDTO cuestionario = gestorCuestionarios.obtenerCuestionario(login);
        if (!cuestionario.isValido()) {
            session.removeAttribute(CandidatoController.SESION_CANDIDATO);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(cuestionario);
        }
        actualizarSesion(session, cuestionario, login.getClaveIngreso());
        return ResponseEntity.ok(cuestionario);
    }

    /** GET /api/cuestionarios/en-curso/instrucciones: instrucciones antes de comenzar (cuestionario ACTIVO). */
    @GetMapping("/en-curso/instrucciones")
    public InstruccionesCuestionarioDTO obtenerInstrucciones(HttpSession session) {
        return gestorCuestionarios.obtenerInstrucciones(clave(session));
    }

    /** POST /api/cuestionarios/en-curso/inicio: Aceptar de las instrucciones, se asignan las preguntas. */
    @PostMapping("/en-curso/inicio")
    public CuestionarioSalidaDTO iniciarCuestionario(HttpSession session) {
        return gestorCuestionarios.iniciarCuestionario(clave(session));
    }

    /** GET /api/cuestionarios/en-curso/bloque: primer bloque sin responder, con sus preguntas y opciones. */
    @GetMapping("/en-curso/bloque")
    public BloqueCuestionarioDTO obtenerBloque(HttpSession session) {
        return gestorCuestionarios.obtenerBloque(clave(session));
    }

    /** POST /api/cuestionarios/en-curso/bloque: Siguiente / Finalizar con las respuestas del bloque. */
    @PostMapping("/en-curso/bloque")
    public CuestionarioSalidaDTO responderBloque(@RequestBody GuardarBloqueCuestionarioEntradaDTO datos,
                                                 HttpSession session) {
        String clave = clave(session);
        datos.setClaveCuestionario(clave);
        CuestionarioSalidaDTO resultado = gestorCuestionarios.responderBloque(datos);
        actualizarSesion(session, resultado, clave);
        return resultado;
    }

    /** DELETE /api/cuestionarios/en-curso: Cancelar / Salir. Los bloques ya guardados permanecen. */
    @DeleteMapping("/en-curso")
    public ResponseEntity<Void> salir(HttpSession session) {
        session.invalidate();
        return ResponseEntity.noContent().build();
    }

    /** Mientras el cuestionario esté ACTIVO o EN_PROCESO la clave queda en la sesión; al terminar se quita. */
    private static void actualizarSesion(HttpSession session, CuestionarioSalidaDTO cuestionario, String clave) {
        ESTADOCUESTIONARIO estado = cuestionario.getEstado();
        if (estado == ESTADOCUESTIONARIO.ACTIVO || estado == ESTADOCUESTIONARIO.EN_PROCESO) {
            session.setAttribute(SESION_CLAVE, clave);
        } else {
            session.removeAttribute(SESION_CLAVE);
            session.removeAttribute(CandidatoController.SESION_CANDIDATO);
        }
    }

    private static String clave(HttpSession session) {
        Object clave = session.getAttribute(SESION_CLAVE);
        if (!(clave instanceof String texto)) {
            throw new IllegalStateException("No hay un cuestionario en curso. Ingrese nuevamente.");
        }
        return texto;
    }
}
