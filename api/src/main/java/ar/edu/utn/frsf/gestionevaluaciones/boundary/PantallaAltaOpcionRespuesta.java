package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import ar.edu.utn.frsf.gestionevaluaciones.control.GestorOpcionesRespuesta;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.OpcionRespuestaEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** CU029 - Dar de alta Opción de Respuesta: nombre, descripción y lista de opciones ordenadas. */
@RestController
@RequestMapping("/api/opciones-respuesta")
@Tag(name = "CU029 - Dar de alta opción de respuesta")
public class PantallaAltaOpcionRespuesta {

    private final GestorOpcionesRespuesta gestorOpcionesRespuesta;

    public PantallaAltaOpcionRespuesta(GestorOpcionesRespuesta gestorOpcionesRespuesta) {
        this.gestorOpcionesRespuesta = gestorOpcionesRespuesta;
    }

    /** Paso 2: botón Aceptar. Responde 201 con el mensaje de éxito o 400 con TODOS los errores. */
    @PostMapping
    @Operation(summary = "Registra una nueva opción de respuesta con sus opciones")
    public ResponseEntity<MensajeSalidaDTO> aceptar(@RequestBody OpcionRespuestaEntradaDTO datos) {
        return Respuestas.segunTipo(gestorOpcionesRespuesta.crearOpcion(datos));
    }
}
