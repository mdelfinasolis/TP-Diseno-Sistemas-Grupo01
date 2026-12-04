package ar.edu.utn.frsf.gestionevaluaciones.controller;

import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.OpcionRespuestaDetalleDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.OpcionRespuestaListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.gestor.GestorOpcionesRespuesta;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Peticiones de la API sobre OpcionRespuesta. */
@RestController
@RequestMapping("/api/opciones-respuesta")
public class OpcionRespuestaController {

    private final GestorOpcionesRespuesta gestorOpcionesRespuesta;

    public OpcionRespuestaController(GestorOpcionesRespuesta gestorOpcionesRespuesta) {
        this.gestorOpcionesRespuesta = gestorOpcionesRespuesta;
    }

    /** GET /api/opciones-respuesta: lista de opciones de respuesta (CU021). */
    @GetMapping
    public List<OpcionRespuestaListadoDTO> listarOpciones() {
        return gestorOpcionesRespuesta.listarOpciones();
    }

    /** GET /api/opciones-respuesta/{nombre}: ítems de la opción, para la grilla de ponderaciones (CU021). */
    @GetMapping("/{nombre}")
    public ResponseEntity<?> obtenerDetalleOpcion(@PathVariable String nombre) {
        OpcionRespuestaDetalleDTO detalle = gestorOpcionesRespuesta.obtenerDetalleOpcion(nombre);
        return detalle == null
                ? ManejadorErrores.error(HttpStatus.NOT_FOUND, "No encontrada", "No existe la opción de respuesta " + nombre)
                : ResponseEntity.ok(detalle);
    }
}
