package ar.edu.utn.frsf.gestionevaluaciones.dto.salida;

/**
 * CU025: evaluación registrada y nombre sugerido para exportar las claves.
 *
 * @param idEvaluacion  identificador de la evaluación creada
 * @param nombreArchivo nombre sugerido: aaaa-mm-dd-hh-mm-NombreFunción.xls
 */
public record EvaluacionCreadaDTO(int idEvaluacion, String nombreArchivo) {
}
