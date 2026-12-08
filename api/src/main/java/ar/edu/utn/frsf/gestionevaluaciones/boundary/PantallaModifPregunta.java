package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import ar.edu.utn.frsf.gestionevaluaciones.control.GestorPreguntas;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.PreguntaEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.PreguntaDetalleDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * CU022 - Modificar Pregunta. Competencia y factor son de solo lectura; las opciones de respuesta y sus
 * ítems se obtienen de CU021 (PantallaAltaPregunta).
 */
@RestController
@RequestMapping("/api/preguntas")
@Tag(name = "CU022 - Modificar pregunta")
public class PantallaModifPregunta {

    private final GestorPreguntas gestorPreguntas;

    public PantallaModifPregunta(GestorPreguntas gestorPreguntas) {
        this.gestorPreguntas = gestorPreguntas;
    }

    /** Paso 1: datos de la pregunta seleccionada en CU020. */
    @GetMapping("/{codigo}")
    @Operation(summary = "Datos de la pregunta con las ponderaciones de cada ítem")
    public PreguntaDetalleDTO abrir(@PathVariable String codigo) {
        return gestorPreguntas.obtenerDetallePregunta(codigo.toUpperCase())
                .orElseThrow(() -> new RecursoNoEncontradoException("La pregunta " + codigo + " no existe."));
    }

    /** Paso 2: botón Aceptar. Responde 200 con "La operación ha culminado con éxito" o 400 con los errores. */
    @PutMapping("/{codigo}")
    @Operation(summary = "Modifica la pregunta y registra la auditoría")
    public ResponseEntity<MensajeSalidaDTO> aceptar(@PathVariable String codigo, @RequestBody PreguntaEntradaDTO datos,
                                                    HttpServletRequest request) {
        datos.setCodigo(codigo.toUpperCase());
        MensajeSalidaDTO mensaje = gestorPreguntas.modificarPregunta(datos, SesionConsultor.usuario(request));
        return ResponseEntity.status(mensaje.esError() ? HttpStatus.BAD_REQUEST : HttpStatus.OK).body(mensaje);
    }
}
