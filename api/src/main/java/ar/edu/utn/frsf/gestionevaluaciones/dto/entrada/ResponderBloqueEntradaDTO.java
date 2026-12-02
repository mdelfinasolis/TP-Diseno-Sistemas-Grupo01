package ar.edu.utn.frsf.gestionevaluaciones.dto.entrada;

import java.util.List;

/**
 * CU026: respuestas del bloque actual enviadas con Siguiente o Finalizar.
 *
 * @param respuestas una respuesta (ítem elegido) por pregunta respondida
 */
public record ResponderBloqueEntradaDTO(List<RespuestaPreguntaEntradaDTO> respuestas) {

    public ResponderBloqueEntradaDTO {
        respuestas = respuestas == null ? List.of() : List.copyOf(respuestas);
    }
}
