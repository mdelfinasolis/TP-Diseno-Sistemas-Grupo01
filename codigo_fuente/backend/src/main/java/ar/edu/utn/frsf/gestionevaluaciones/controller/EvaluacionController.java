package ar.edu.utn.frsf.gestionevaluaciones.controller;

import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.EvaluarCandidatosEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroPuestoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.OrdenMeritoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.excel.ExportacionCandidatosExcelDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.excel.ExportarClavesExcelEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.EvaluacionCreadaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.EvaluacionListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.OrdenMeritoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.PuestoOrdenMeritoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.gestor.GestorEvaluaciones;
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
import java.util.List;

/** Peticiones de la API sobre Evaluacion: registrar y exportar (CU025), y orden de mérito (CU028). */
@RestController
@RequestMapping("/api/evaluaciones")
public class EvaluacionController {

    private final GestorEvaluaciones gestorEvaluaciones;
    private final GeneradorArchivoExcel generadorArchivoExcel;

    public EvaluacionController(GestorEvaluaciones gestorEvaluaciones, GeneradorArchivoExcel generadorArchivoExcel) {
        this.gestorEvaluaciones = gestorEvaluaciones;
        this.generadorArchivoExcel = generadorArchivoExcel;
    }

    /** POST /api/evaluaciones: CU025 paso 13, crea la evaluación y un cuestionario ACTIVO por candidato. */
    @PostMapping
    public ResponseEntity<EvaluacionCreadaDTO> evaluarCandidatos(@RequestBody EvaluarCandidatosEntradaDTO datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(gestorEvaluaciones.evaluarCandidatos(datos));
    }

    /** GET /api/evaluaciones/{id}/exportacion?nombreArchivo=: CU025 paso 16, descarga el .xls con candidatos y claves. */
    @GetMapping("/{id}/exportacion")
    public ResponseEntity<byte[]> exportarCandidatosConClaves(@PathVariable int id,
                                                              @RequestParam(required = false) String nombreArchivo)
            throws IOException {
        ExportacionCandidatosExcelDTO exportacion = gestorEvaluaciones.exportarCandidatosConClaves(
                new ExportarClavesExcelEntradaDTO(id, null, nombreArchivo));
        byte[] contenido = generadorArchivoExcel.generar(exportacion);
        ContentDisposition disposicion = ContentDisposition.attachment()
                .filename(exportacion.getArchivo().getNombreArchivo(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicion.toString())
                .contentType(MediaType.parseMediaType("application/vnd.ms-excel"))
                .body(contenido);
    }

    /** GET /api/evaluaciones/puestos?codigo&amp;nombre&amp;empresa: CU028, puestos con candidatos y evaluaciones completas. */
    @GetMapping("/puestos")
    public List<PuestoOrdenMeritoDTO> buscarPuestosOrdenMerito(@RequestParam(required = false) String codigo,
                                                               @RequestParam(required = false) String nombre,
                                                               @RequestParam(required = false) String empresa) {
        return gestorEvaluaciones.buscarPuestosOrdenMerito(new FiltroPuestoEntradaDTO(codigo, nombre, empresa));
    }

    /** GET /api/evaluaciones?codigoPuesto=1515: CU028, evaluaciones del puesto seleccionado (vacía en 6.A). */
    @GetMapping
    public List<EvaluacionListadoDTO> listarEvaluacionesPuesto(@RequestParam String codigoPuesto) {
        return gestorEvaluaciones.listarEvaluacionesPuesto(codigoPuesto);
    }

    /** POST /api/evaluaciones/orden-merito: CU028, orden de mérito de las evaluaciones elegidas (o TODAS). */
    @PostMapping("/orden-merito")
    public OrdenMeritoDTO emitirOrdenMerito(@RequestBody OrdenMeritoEntradaDTO datos) {
        return gestorEvaluaciones.emitirOrdenMerito(datos);
    }
}
