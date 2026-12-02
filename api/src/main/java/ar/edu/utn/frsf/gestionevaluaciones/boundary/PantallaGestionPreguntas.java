package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import ar.edu.utn.frsf.gestionevaluaciones.control.GestorCompetencias;
import ar.edu.utn.frsf.gestionevaluaciones.control.GestorFactores;
import ar.edu.utn.frsf.gestionevaluaciones.control.GestorPreguntas;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroFactorEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroPreguntaEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CompetenciaListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.FactorListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.PreguntaListadoDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * CU020 - Gestionar Preguntas: criterios de búsqueda (competencia, factor, nombre) y grilla.
 * Los botones Nuevo / Modificar / Eliminar invocan CU021 / CU022 / CU023 (la baja se resuelve aquí).
 */
@RestController
@RequestMapping("/api/preguntas")
@Tag(name = "CU020 - Gestionar preguntas")
public class PantallaGestionPreguntas {

    private final GestorPreguntas gestorPreguntas;
    private final GestorCompetencias gestorCompetencias;
    private final GestorFactores gestorFactores;

    public PantallaGestionPreguntas(GestorPreguntas gestorPreguntas, GestorCompetencias gestorCompetencias,
                                    GestorFactores gestorFactores) {
        this.gestorPreguntas = gestorPreguntas;
        this.gestorCompetencias = gestorCompetencias;
        this.gestorFactores = gestorFactores;
    }

    /** Paso 1: lista desplegable de competencias (también la usa CU021). */
    @GetMapping("/competencias")
    @Operation(summary = "Competencias vigentes para los criterios de búsqueda")
    public List<CompetenciaListadoDTO> seleccionarOpcionPreguntas() {
        return gestorCompetencias.listarCompetencias();
    }

    /** Al seleccionar una competencia se cargan sus factores (también lo usa CU021). */
    @GetMapping("/factores")
    @Operation(summary = "Factores vigentes de una competencia")
    public List<FactorListadoDTO> seleccionarCompetencia(@RequestParam(required = false) String codigoCompetencia) {
        if (codigoCompetencia == null || codigoCompetencia.isBlank()) {
            return List.of();
        }
        return gestorFactores.buscarFactores(new FiltroFactorEntradaDTO(codigoCompetencia, ""));
    }

    /** Botón Buscar. Sin filtros se devuelven todas las preguntas vigentes. */
    @GetMapping
    @Operation(summary = "Busca preguntas por competencia, factor y nombre (contiene)")
    public List<PreguntaListadoDTO> buscar(@RequestParam(required = false) String codigoCompetencia,
                                           @RequestParam(required = false) String codigoFactor,
                                           @RequestParam(required = false) String nombre) {
        return gestorPreguntas.buscarPreguntas(new FiltroPreguntaEntradaDTO(codigoCompetencia, codigoFactor, nombre));
    }

    /**
     * CU023 - Dar de baja Pregunta: el consultor confirmó con ELIMINAR. Baja lógica y registro de auditoría.
     * Responde 200 con "Los datos de la pregunta X han sido eliminados del sistema." o 404 si no existe.
     */
    @DeleteMapping("/{codigo}")
    @Operation(summary = "CU023 - Da de baja (lógica) la pregunta y registra la auditoría")
    public ResponseEntity<MensajeSalidaDTO> confirmarEliminacion(@PathVariable String codigo, HttpServletRequest request) {
        MensajeSalidaDTO mensaje = gestorPreguntas.darDeBajaPregunta(codigo.toUpperCase(), SesionConsultor.usuario(request));
        return ResponseEntity.status(mensaje.esError() ? HttpStatus.NOT_FOUND : HttpStatus.OK).body(mensaje);
    }
}
