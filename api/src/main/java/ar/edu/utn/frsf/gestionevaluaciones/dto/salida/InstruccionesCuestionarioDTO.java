package ar.edu.utn.frsf.gestionevaluaciones.dto.salida;

import java.util.List;

/**
 * CU026: instrucciones que se muestran antes de comenzar un cuestionario ACTIVO.
 *
 * @param nombreCandidato nombre del candidato
 * @param nombrePuesto    puesto para el que se lo evalúa
 * @param encabezado      advertencia inicial
 * @param items           instrucciones
 * @param pie             aclaración final
 * @param tiempoTotal     tiempo máximo en formato hh:mm:ss
 */
public record InstruccionesCuestionarioDTO(String nombreCandidato, String nombrePuesto, String encabezado,
                                           List<String> items, String pie, String tiempoTotal) {
}
