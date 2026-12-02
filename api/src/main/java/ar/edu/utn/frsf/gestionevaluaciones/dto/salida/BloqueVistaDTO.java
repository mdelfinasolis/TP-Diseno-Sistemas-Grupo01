package ar.edu.utn.frsf.gestionevaluaciones.dto.salida;

import java.util.List;

/**
 * CU026: bloque (paso del wizard) con sus preguntas y opciones.
 *
 * @param nroBloque         número de bloque (desde 1)
 * @param cantidadBloques   total de bloques del cuestionario
 * @param ultimoBloque      si es el último (el botón dice Finalizar)
 * @param progreso          porcentaje de avance (0 a 100)
 * @param segundosRestantes tiempo que queda para completar el cuestionario
 * @param preguntas         preguntas del bloque con sus opciones de respuesta
 */
public record BloqueVistaDTO(int nroBloque, int cantidadBloques, boolean ultimoBloque, int progreso,
                             long segundosRestantes, List<PreguntaVistaDTO> preguntas) {

    /**
     * Pregunta del bloque.
     *
     * @param codigoPregunta código de la pregunta
     * @param enunciado      texto de la pregunta
     * @param opciones       ítems de la opción de respuesta, ordenados
     */
    public record PreguntaVistaDTO(String codigoPregunta, String enunciado, List<OpcionCuestionarioDTO> opciones) {
    }
}
