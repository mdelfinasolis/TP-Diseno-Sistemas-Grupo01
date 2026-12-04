package ar.edu.utn.frsf.gestionevaluaciones.controller;

import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroPreguntaEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.PreguntaEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.PreguntaListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.gestor.GestorPreguntas;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Peticiones de la API sobre Pregunta: búsqueda (CU020) y alta (CU021). */
@RestController
@RequestMapping("/api/preguntas")
public class PreguntaController {

    private final GestorPreguntas gestorPreguntas;

    public PreguntaController(GestorPreguntas gestorPreguntas) {
        this.gestorPreguntas = gestorPreguntas;
    }

    /** GET /api/preguntas?codigoCompetencia&amp;codigoFactor&amp;nombre: sin filtros devuelve todas. */
    @GetMapping
    public List<PreguntaListadoDTO> buscarPreguntas(@RequestParam(required = false) String codigoCompetencia,
                                                    @RequestParam(required = false) String codigoFactor,
                                                    @RequestParam(required = false) String nombre) {
        return gestorPreguntas.buscarPreguntas(new FiltroPreguntaEntradaDTO(codigoCompetencia, codigoFactor, nombre));
    }

    /** POST /api/preguntas: 201 con el mensaje de éxito, o 400 con TODOS los errores de validación. */
    @PostMapping
    public ResponseEntity<MensajeSalidaDTO> crearPregunta(@RequestBody PreguntaEntradaDTO datos) {
        MensajeSalidaDTO mensaje = gestorPreguntas.crearPregunta(datos);
        HttpStatus estado = MensajeSalidaDTO.EXITO.equals(mensaje.getTipo()) ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(estado).body(mensaje);
    }
}
