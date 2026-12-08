package ar.edu.utn.frsf.gestionevaluaciones.dto.entrada;

/**
 * CU009: competencia requerida por el puesto.
 *
 * @param codigoCompetencia código de la competencia
 * @param ponderacionMinima ponderación deseada (0 a 10)
 */
public record CompetenciaPuestoEntradaDTO(String codigoCompetencia, Integer ponderacionMinima) {
}
