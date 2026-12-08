package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import ar.edu.utn.frsf.gestionevaluaciones.control.GestorEmpresas;
import ar.edu.utn.frsf.gestionevaluaciones.control.GestorPuestos;
import ar.edu.utn.frsf.gestionevaluaciones.control.GestorReportes;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroFuncionEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.OrdenMeritoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.EmpresaListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.EvaluacionListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.OrdenMeritoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.PuestoListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.PuestoOrdenMeritoDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * CU028 - Emitir orden de mérito. Búsqueda de puestos, selección de evaluaciones (o TODAS) y listado
 * de candidatos. La impresión la resuelve el navegador del consultor.
 */
@RestController
@RequestMapping("/api/orden-merito")
@Tag(name = "CU028 - Emitir orden de mérito")
public class PantallaOrdenMerito {

    static final String MENSAJE_SIN_EVALUACIONES = "El puesto seleccionado no posee evaluaciones.";
    static final String MENSAJE_SIN_SELECCION = "Debe seleccionar al menos una evaluación.";

    private final GestorReportes gestorReportes;
    private final GestorPuestos gestorPuestos;
    private final GestorEmpresas gestorEmpresas;

    public PantallaOrdenMerito(GestorReportes gestorReportes, GestorPuestos gestorPuestos,
                               GestorEmpresas gestorEmpresas) {
        this.gestorReportes = gestorReportes;
        this.gestorPuestos = gestorPuestos;
        this.gestorEmpresas = gestorEmpresas;
    }

    /** Paso 1: lista desplegable de nombres de puesto. */
    @GetMapping("/lista-puestos")
    @Operation(summary = "Puestos vigentes para el filtro por nombre")
    public List<PuestoListadoDTO> listarPuestos() {
        return gestorPuestos.listarPuestos();
    }

    /** Paso 1: lista desplegable de empresas. */
    @GetMapping("/lista-empresas")
    @Operation(summary = "Empresas para el filtro")
    public List<EmpresaListadoDTO> listarEmpresas() {
        return gestorEmpresas.listarEmpresas();
    }

    /** Botón Buscar: puestos con su cantidad de candidatos y evaluaciones completas. */
    @GetMapping("/puestos")
    @Operation(summary = "Busca puestos por código (contiene), nombre y empresa")
    public List<PuestoOrdenMeritoDTO> buscar(@RequestParam(required = false) String codigo,
                                             @RequestParam(required = false) String nombre,
                                             @RequestParam(required = false) String empresa) {
        return gestorReportes.buscarPuestosOrdenMerito(new FiltroFuncionEntradaDTO(codigo, nombre, empresa));
    }

    /** Botón "Emitir el orden de mérito" con el puesto seleccionado: sus evaluaciones (404 si no tiene). */
    @GetMapping("/puestos/{codigoPuesto}/evaluaciones")
    @Operation(summary = "Evaluaciones del puesto")
    public List<EvaluacionListadoDTO> emitirOrdenMerito(@PathVariable String codigoPuesto) {
        List<EvaluacionListadoDTO> evaluaciones = gestorReportes.listarEvaluacionesPuesto(codigoPuesto.toUpperCase());
        if (evaluaciones.isEmpty()) {
            throw new RecursoNoEncontradoException(MENSAJE_SIN_EVALUACIONES);
        }
        return evaluaciones;
    }

    /** El consultor selecciona las evaluaciones (o TODAS) y presiona Emitir. */
    @PostMapping
    @Operation(summary = "Emite el orden de mérito de las evaluaciones seleccionadas")
    public ResponseEntity<?> seleccionarEvaluaciones(@RequestBody OrdenMeritoEntradaDTO datos) {
        if (!datos.isTodasLasEvaluaciones() && datos.getIdsEvaluaciones().isEmpty()) {
            return ManejadorErrores.error(HttpStatus.BAD_REQUEST, "Sin evaluaciones", MENSAJE_SIN_SELECCION);
        }
        OrdenMeritoDTO ordenMerito = gestorReportes.emitirOrdenMerito(datos);
        return ResponseEntity.ok(ordenMerito);
    }
}
