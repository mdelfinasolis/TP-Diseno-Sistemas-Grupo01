package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import ar.edu.utn.frsf.gestionevaluaciones.control.GestorOpcionesRespuesta;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroOpcionRespuestaEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.OpcionRespuestaListadoDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * CU024 - Gestionar Opciones de Respuesta: búsqueda por nombre (criterio "contiene").
 * Nuevo invoca CU029; Modificar (CU030) y Eliminar (CU031) quedan fuera del alcance.
 */
@RestController
@RequestMapping("/api/opciones-respuesta")
@Tag(name = "CU024 - Gestionar opciones de respuesta")
public class PantallaGestionOpcionesRespuesta {

    private final GestorOpcionesRespuesta gestorOpcionesRespuesta;

    public PantallaGestionOpcionesRespuesta(GestorOpcionesRespuesta gestorOpcionesRespuesta) {
        this.gestorOpcionesRespuesta = gestorOpcionesRespuesta;
    }

    /** Botón Buscar. Sin nombre devuelve todas las opciones de respuesta. */
    @GetMapping
    @Operation(summary = "Busca opciones de respuesta cuyo nombre contiene el texto")
    public List<OpcionRespuestaListadoDTO> buscar(@RequestParam(required = false) String nombre) {
        return gestorOpcionesRespuesta.buscarOpciones(new FiltroOpcionRespuestaEntradaDTO(nombre));
    }
}
