package ar.edu.utn.frsf.gestionevaluaciones.dto.entrada;

/**
 * CU017: datos de un nuevo factor.
 *
 * @param codigo            código (único)
 * @param nombre            nombre (único dentro de la competencia)
 * @param descripcion       descripción
 * @param nroOrden          orden del factor dentro de la competencia (desde 1)
 * @param codigoCompetencia competencia a la que pertenece
 */
public record FactorEntradaDTO(String codigo, String nombre, String descripcion, Integer nroOrden,
                               String codigoCompetencia) {
}
