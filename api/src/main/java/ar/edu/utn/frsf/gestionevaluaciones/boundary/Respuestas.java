package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/** Arma la respuesta HTTP de una operación según el tipo del mensaje del gestor. */
final class Respuestas {

    private Respuestas() {
    }

    /**
     * 201 si el mensaje es de éxito; 400 con los errores de validación en caso contrario.
     *
     * @param mensaje resultado de la operación
     * @return la respuesta HTTP con el mensaje
     */
    static ResponseEntity<MensajeSalidaDTO> segunTipo(MensajeSalidaDTO mensaje) {
        HttpStatus estado = MensajeSalidaDTO.EXITO.equals(mensaje.getTipo()) ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(estado).body(mensaje);
    }
}
