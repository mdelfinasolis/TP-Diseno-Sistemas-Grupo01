package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import ar.edu.utn.frsf.gestionevaluaciones.control.GestorCandidatos;
import ar.edu.utn.frsf.gestionevaluaciones.control.importacion.ArchivoInvalidoException;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.ImportarCandidatosEntradaDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;

/**
 * CU006 - Importar Candidatos: el consultor selecciona el archivo .csv del sistema de gestión de
 * candidatos y CV; se responde la estadística de candidatos creados, actualizados y eliminados.
 */
@RestController
@RequestMapping("/api/candidatos")
@Tag(name = "CU006 - Importar candidatos")
public class PantallaImportarCandidatos {

    static final String MENSAJE_SIN_ARCHIVO = "Debe seleccionar un archivo .csv.";

    private final GestorCandidatos gestorCandidatos;

    public PantallaImportarCandidatos(GestorCandidatos gestorCandidatos) {
        this.gestorCandidatos = gestorCandidatos;
    }

    /** Botón Importar con el archivo seleccionado (multipart, campo "archivo"). */
    @PostMapping(value = "/importacion", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Importa los candidatos del archivo .csv y devuelve la estadística")
    public ResponseEntity<?> importar(@RequestParam(value = "archivo", required = false) MultipartFile archivo)
            throws IOException {
        if (archivo == null || archivo.isEmpty() || archivo.getOriginalFilename() == null
                || !archivo.getOriginalFilename().toLowerCase(Locale.ROOT).endsWith(".csv")) {
            return ManejadorErrores.error(HttpStatus.BAD_REQUEST, "Archivo inválido", MENSAJE_SIN_ARCHIVO);
        }
        try {
            return ResponseEntity.ok(gestorCandidatos.importarCandidatos(
                    new ImportarCandidatosEntradaDTO(archivo.getOriginalFilename(), archivo.getBytes())));
        } catch (ArchivoInvalidoException e) {
            return ManejadorErrores.error(HttpStatus.BAD_REQUEST, "Archivo inválido", e.getMessage());
        }
    }
}
