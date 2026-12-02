package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import ar.edu.utn.frsf.gestionevaluaciones.control.GestorCandidatos;
import ar.edu.utn.frsf.gestionevaluaciones.control.GestorEvaluaciones;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.EvaluarCandidatosEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroCandidatoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroFuncionEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.SeleccionCandidatosEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.excel.ExportacionCandidatosExcelDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.excel.ExportarClavesExcelEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CandidatoClaveDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CandidatoEvaluadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CompetenciaRequeridaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.EvaluacionCreadaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.FuncionBusquedaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * CU025 - Evaluar a Candidatos. Paso 1: búsqueda y selección de candidatos; paso 2: función o puesto y
 * competencias requeridas; paso 3: claves de ingreso, registro de la evaluación y exportación a .xls.
 * Las claves generadas quedan en la sesión hasta que el consultor presiona Finalizar.
 */
@RestController
@RequestMapping("/api/evaluaciones")
@Tag(name = "CU025 - Evaluar candidatos")
public class PantallaEvaluarCandidatos {

    static final String MENSAJE_SIN_CANDIDATOS = "Se debe seleccionar al menos un candidato.";
    static final String MENSAJE_SIN_FUNCION = "Se debe seleccionar al menos una función o puesto.";
    static final String MENSAJE_NO_EVALUABLE = "La función o puesto tiene competencias que no pueden evaluarse.";
    static final String MENSAJE_SIN_CLAVES = "Primero se deben generar las claves de ingreso.";
    static final String MENSAJE_YA_EVALUADOS =
            "Algunos candidatos ya tienen un cuestionario activo o en proceso: debe quitarlos.";

    private static final String SESION_PUESTO = "cu025.puesto";
    private static final String SESION_CLAVES = "cu025.claves";
    private static final DateTimeFormatter FORMATO_NOMBRE_ARCHIVO = DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm");

    private final GestorEvaluaciones gestorEvaluaciones;
    private final GestorCandidatos gestorCandidatos;
    private final GeneradorExcelClaves generadorExcel;

    @Value("${app.cuestionario.preguntas-por-bloque}")
    private int preguntasPorBloque;

    public PantallaEvaluarCandidatos(GestorEvaluaciones gestorEvaluaciones, GestorCandidatos gestorCandidatos,
                                     GeneradorExcelClaves generadorExcel) {
        this.gestorEvaluaciones = gestorEvaluaciones;
        this.gestorCandidatos = gestorCandidatos;
        this.generadorExcel = generadorExcel;
    }

    /** Paso 3: búsqueda de candidatos (sin filtros devuelve todos). */
    @GetMapping("/candidatos")
    @Operation(summary = "Busca candidatos por apellido, nombre (contiene) y número de candidato")
    public List<CandidatoEvaluadoDTO> buscarCandidatos(@RequestParam(required = false) String apellido,
                                                       @RequestParam(required = false) String nombre,
                                                       @RequestParam(required = false) Integer nroCandidato) {
        return gestorCandidatos.buscarCandidatos(new FiltroCandidatoEntradaDTO(apellido, nombre, nroCandidato));
    }

    /**
     * Botón Siguiente del paso 1 (6.A): devuelve los candidatos que ya tienen un cuestionario ACTIVO
     * o EN_PROCESO (lista vacía si todos pueden evaluarse).
     */
    @PostMapping("/verificacion")
    @Operation(summary = "Candidatos seleccionados que no pueden evaluarse (cuestionario activo o en proceso)")
    public ResponseEntity<?> verificarCandidatos(@RequestBody SeleccionCandidatosEntradaDTO datos) {
        if (datos.nrosCandidatos().isEmpty()) {
            return ManejadorErrores.error(HttpStatus.BAD_REQUEST, "Sin candidatos", MENSAJE_SIN_CANDIDATOS);
        }
        return ResponseEntity.ok(gestorEvaluaciones.verificarCuestionariosActivos(datos.nrosCandidatos()));
    }

    /** Paso 7: funciones o puestos disponibles. */
    @GetMapping("/funciones")
    @Operation(summary = "Funciones o puestos que se pueden evaluar")
    public List<FuncionBusquedaDTO> listarFunciones() {
        return gestorEvaluaciones.buscarFunciones(new FiltroFuncionEntradaDTO());
    }

    /** Paso 9: competencias requeridas por la función o puesto, indicando si pueden evaluarse (9.A). */
    @GetMapping("/funciones/{codigoPuesto}/competencias")
    @Operation(summary = "Competencias requeridas por el puesto y si son evaluables")
    public List<CompetenciaRequeridaDTO> seleccionarPuesto(@PathVariable String codigoPuesto) {
        return gestorEvaluaciones.listarCompetenciasRequeridas(codigoPuesto.toUpperCase());
    }

    /** Botón Siguiente del paso 2 (pasos 10 y 11): genera las claves de ingreso de cada candidato. */
    @PostMapping("/claves")
    @Operation(summary = "Genera las claves de ingreso para los candidatos y el puesto elegidos")
    public ResponseEntity<?> generarClaves(@RequestBody SeleccionCandidatosEntradaDTO datos, HttpSession session) {
        if (datos.nrosCandidatos().isEmpty()) {
            return ManejadorErrores.error(HttpStatus.BAD_REQUEST, "Sin candidatos", MENSAJE_SIN_CANDIDATOS);
        }
        FuncionBusquedaDTO puesto = listarFunciones().stream()
                .filter(f -> f.getCodigo().equals(datos.codigoPuesto()))
                .findFirst()
                .orElse(null);
        if (puesto == null) {
            return ManejadorErrores.error(HttpStatus.BAD_REQUEST, "Sin función", MENSAJE_SIN_FUNCION);
        }
        boolean evaluable = gestorEvaluaciones.listarCompetenciasRequeridas(puesto.getCodigo()).stream()
                .allMatch(CompetenciaRequeridaDTO::isEvaluable);
        if (!evaluable) {
            return ManejadorErrores.error(HttpStatus.BAD_REQUEST, "Función no evaluable", MENSAJE_NO_EVALUABLE);
        }
        List<CandidatoClaveDTO> claves = gestorEvaluaciones.generarClaves(datos.nrosCandidatos());
        session.setAttribute(SESION_PUESTO, puesto);
        session.setAttribute(SESION_CLAVES, new ArrayList<>(claves));
        return ResponseEntity.ok(claves);
    }

    /** Botón Finalizar (pasos 12 y 13): registra la evaluación y los cuestionarios ACTIVO. */
    @PostMapping
    @Operation(summary = "Registra la evaluación con las claves generadas")
    @SuppressWarnings("unchecked")
    public ResponseEntity<?> finalizar(HttpSession session) {
        List<CandidatoClaveDTO> claves = (List<CandidatoClaveDTO>) session.getAttribute(SESION_CLAVES);
        FuncionBusquedaDTO puesto = (FuncionBusquedaDTO) session.getAttribute(SESION_PUESTO);
        if (claves == null || puesto == null) {
            return ManejadorErrores.error(HttpStatus.BAD_REQUEST, "Sin claves", MENSAJE_SIN_CLAVES);
        }
        try {
            int idEvaluacion = gestorEvaluaciones.evaluarCandidatos(
                    new EvaluarCandidatosEntradaDTO(puesto.getCodigo(), claves, preguntasPorBloque));
            session.removeAttribute(SESION_CLAVES);
            session.removeAttribute(SESION_PUESTO);
            String nombreArchivo = LocalDateTime.now().format(FORMATO_NOMBRE_ARCHIVO) + "-" + puesto.getNombre() + ".xls";
            return ResponseEntity.status(HttpStatus.CREATED).body(new EvaluacionCreadaDTO(idEvaluacion, nombreArchivo));
        } catch (IllegalStateException e) {
            // Otro consultor evaluó a alguno de los candidatos mientras tanto
            List<String> nombres = gestorEvaluaciones.verificarCuestionariosActivos(
                            claves.stream().map(CandidatoClaveDTO::getNroCandidato).toList()).stream()
                    .map(c -> c.getApellido() + ", " + c.getNombre())
                    .toList();
            return ResponseEntity.status(HttpStatus.CONFLICT).body(new MensajeSalidaDTO(MensajeSalidaDTO.ERROR,
                    "Candidatos ya evaluados", MENSAJE_YA_EVALUADOS, nombres));
        }
    }

    /** Botón Guardar del diálogo de exportación (paso 16): descarga el .xls con los candidatos y sus claves. */
    @GetMapping("/{idEvaluacion}/exportacion")
    @Operation(summary = "Descarga el .xls con los candidatos y claves de la evaluación")
    public ResponseEntity<byte[]> exportar(@PathVariable int idEvaluacion,
                                           @RequestParam(required = false) String nombreArchivo) throws IOException {
        ExportacionCandidatosExcelDTO exportacion = gestorEvaluaciones.exportarCandidatosConClaves(
                new ExportarClavesExcelEntradaDTO(idEvaluacion, null, nombreArchivo));
        if (exportacion.getCandidatos().isEmpty()) {
            throw new RecursoNoEncontradoException("La evaluación " + idEvaluacion + " no existe.");
        }
        ContentDisposition disposicion = ContentDisposition.attachment()
                .filename(exportacion.getArchivo().getNombreArchivo(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicion.toString())
                .contentType(MediaType.parseMediaType("application/vnd.ms-excel"))
                .body(generadorExcel.generar(exportacion));
    }
}
