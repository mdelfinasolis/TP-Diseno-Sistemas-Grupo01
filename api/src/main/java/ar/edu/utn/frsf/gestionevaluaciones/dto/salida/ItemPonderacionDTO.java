package ar.edu.utn.frsf.gestionevaluaciones.dto.salida;

/**
 * CU022: ítem de la opción de respuesta con la ponderación que le asigna la pregunta.
 *
 * @param orden       orden del ítem
 * @param descripcion texto del ítem
 * @param ponderacion ponderación (0 a 10)
 */
public record ItemPonderacionDTO(int orden, String descripcion, double ponderacion) {
}
