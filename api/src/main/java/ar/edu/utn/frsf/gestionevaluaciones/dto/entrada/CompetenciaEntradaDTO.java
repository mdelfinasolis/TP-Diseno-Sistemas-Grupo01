package ar.edu.utn.frsf.gestionevaluaciones.dto.entrada;

/**
 * CU013: datos de una nueva competencia.
 *
 * @param codigo      código (único)
 * @param nombre      nombre (único)
 * @param descripcion descripción
 * @param tipo        tipo de competencia (opcional)
 */
public record CompetenciaEntradaDTO(String codigo, String nombre, String descripcion, String tipo) {
}
