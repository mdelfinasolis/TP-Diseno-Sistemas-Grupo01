package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import ar.edu.utn.frsf.gestionevaluaciones.control.GestorOpcionesRespuesta;
import ar.edu.utn.frsf.gestionevaluaciones.control.GestorPreguntas;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.PreguntaEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.OpcionRespuestaDetalleDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.OpcionRespuestaListadoDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * CU021 - Dar de alta Pregunta. Las competencias y factores se obtienen de CU020
 * (PantallaGestionPreguntas); aquí se cargan las opciones de respuesta y se registra la pregunta.
 */
@RestController
@RequestMapping("/api/preguntas")
@Tag(name = "CU021 - Dar de alta pregunta")
public class PantallaAltaPregunta {

    private final GestorPreguntas gestorPreguntas;
    private final GestorOpcionesRespuesta gestorOpcionesRespuesta;

    public PantallaAltaPregunta(GestorPreguntas gestorPreguntas, GestorOpcionesRespuesta gestorOpcionesRespuesta) {
        this.gestorPreguntas = gestorPreguntas;
        this.gestorOpcionesRespuesta = gestorOpcionesRespuesta;
    }

    /** Paso 1: lista de opciones de respuesta (también la usa CU022). */
    @GetMapping("/opciones-respuesta")
    @Operation(summary = "Opciones de respuesta vigentes")
    public List<OpcionRespuestaListadoDTO> abrir() {
        return gestorOpcionesRespuesta.listarOpciones();
    }

    /** Al seleccionar la opción de respuesta se muestra la grilla de ítems (orden, descripción, ponderación). */
    @GetMapping("/opciones-respuesta/{nombre}")
    @Operation(summary = "Ítems de una opción de respuesta, ordenados")
    public OpcionRespuestaDetalleDTO seleccionarOpcionRespuesta(@PathVariable String nombre) {
        OpcionRespuestaDetalleDTO detalle = gestorOpcionesRespuesta.obtenerDetalleOpcion(nombre.toUpperCase());
        if (detalle == null) {
            throw new RecursoNoEncontradoException("La opción de respuesta " + nombre + " no existe.");
        }
        return detalle;
    }

    /** Botón Aceptar: valida y registra la pregunta. Ante errores responde 400 con TODOS los errores. */
    @PostMapping
    @Operation(summary = "Registra una nueva pregunta con las ponderaciones de cada ítem")
    public ResponseEntity<MensajeSalidaDTO> aceptar(@RequestBody PreguntaEntradaDTO datos) {
        return Respuestas.segunTipo(gestorPreguntas.crearPregunta(datos));
    }
}
