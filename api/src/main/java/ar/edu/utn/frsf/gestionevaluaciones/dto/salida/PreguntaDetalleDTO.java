package ar.edu.utn.frsf.gestionevaluaciones.dto.salida;

import java.util.List;

/**
 * CU022: datos de la pregunta a modificar.
 *
 * @param codigo                código de la pregunta
 * @param nombre                nombre
 * @param enunciado             texto de la pregunta
 * @param descripcion           descripción
 * @param codigoCompetencia     competencia (solo lectura)
 * @param nombreCompetencia     nombre de la competencia
 * @param codigoFactor          factor (solo lectura)
 * @param nombreFactor          nombre del factor
 * @param nombreOpcionRespuesta opción de respuesta seleccionada
 * @param items                 ítems de la opción con la ponderación de cada uno
 */
public record PreguntaDetalleDTO(String codigo, String nombre, String enunciado, String descripcion,
                                 String codigoCompetencia, String nombreCompetencia, String codigoFactor,
                                 String nombreFactor, String nombreOpcionRespuesta, List<ItemPonderacionDTO> items) {
}
