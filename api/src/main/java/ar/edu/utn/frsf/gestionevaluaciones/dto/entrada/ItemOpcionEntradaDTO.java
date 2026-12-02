package ar.edu.utn.frsf.gestionevaluaciones.dto.entrada;

/**
 * CU029: opción de la lista (orden de visualización y descripción).
 *
 * @param orden       orden de visualización (consecutivo desde 1)
 * @param descripcion texto de la opción
 */
public record ItemOpcionEntradaDTO(Integer orden, String descripcion) {
}
