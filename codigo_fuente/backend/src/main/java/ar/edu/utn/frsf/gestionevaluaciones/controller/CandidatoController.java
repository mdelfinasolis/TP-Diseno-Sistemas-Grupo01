package ar.edu.utn.frsf.gestionevaluaciones.controller;

import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroCandidatoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.LoginCandidatoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CandidatoEvaluadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.gestor.GestorCandidatos;
import ar.edu.utn.frsf.gestionevaluaciones.gestor.GestorCuestionarios;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Peticiones de la API sobre Candidato: búsqueda (CU025) y autenticación del candidato (CU001 3.A). */
@RestController
@RequestMapping("/api/candidatos")
public class CandidatoController {

    /** Datos del candidato autenticado en CU001; CU026 (CuestionarioController.ingresar) los usa para ingresar. */
    static final String SESION_CANDIDATO = "candidato";

    private final GestorCandidatos gestorCandidatos;

    public CandidatoController(GestorCandidatos gestorCandidatos) {
        this.gestorCandidatos = gestorCandidatos;
    }

    /** GET /api/candidatos?apellido&amp;nombre&amp;nroCandidato: CU025 paso 3 (sin filtros, todos). */
    @GetMapping
    public List<CandidatoEvaluadoDTO> buscarCandidatos(@RequestParam(required = false) String apellido,
                                                       @RequestParam(required = false) String nombre,
                                                       @RequestParam(required = false) Integer nroCandidato) {
        return gestorCandidatos.buscarCandidatos(new FiltroCandidatoEntradaDTO(apellido, nombre, nroCandidato));
    }

    /**
     * POST /api/candidatos/autenticacion: CU001 3.A.2. Si los datos son válidos quedan en la sesión y el
     * frontend invoca CU026 (POST /api/cuestionarios/ingreso).
     */
    @PostMapping("/autenticacion")
    public ResponseEntity<MensajeSalidaDTO> autenticarCandidato(@RequestBody LoginCandidatoEntradaDTO datos,
                                                                HttpServletRequest request) {
        HttpSession session = request.getSession(true);
        session.removeAttribute(ConsultorController.SESION_CONSULTOR);
        session.removeAttribute(CuestionarioController.SESION_CLAVE);
        session.removeAttribute(SESION_CANDIDATO);
        if (!gestorCandidatos.autenticarCandidato(datos)) {
            // 3.A.2.1 a 3.A.2.5: mismo mensaje que CU026
            return ManejadorErrores.error(HttpStatus.UNAUTHORIZED, "Datos inválidos",
                    GestorCuestionarios.MENSAJE_DATOS_INVALIDOS);
        }
        request.changeSessionId();
        session.setAttribute(SESION_CANDIDATO, datos);
        return ResponseEntity.ok(new MensajeSalidaDTO(MensajeSalidaDTO.EXITO, "Candidato autenticado", null, null));
    }
}
