package ar.edu.utn.frsf.gestionevaluaciones.dto.entrada;

import java.util.List;

/**
 * CU029: datos de una nueva opción de respuesta.
 *
 * @param nombre      nombre (único)
 * @param descripcion descripción
 * @param items       lista de opciones con su orden de visualización
 */
public record OpcionRespuestaEntradaDTO(String nombre, String descripcion, List<ItemOpcionEntradaDTO> items) {

    public OpcionRespuestaEntradaDTO {
        items = items == null ? List.of() : List.copyOf(items);
    }
}
