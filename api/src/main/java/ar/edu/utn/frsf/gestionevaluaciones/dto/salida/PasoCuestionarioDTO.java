package ar.edu.utn.frsf.gestionevaluaciones.dto.salida;

import ar.edu.utn.frsf.gestionevaluaciones.entity.ESTADOCUESTIONARIO;

import java.util.List;

/**
 * CU026: paso del cuestionario que debe mostrar la pantalla del candidato.
 *
 * @param paso                  INSTRUCCIONES, BLOQUE o FIN
 * @param nombreCandidato       nombre que se muestra arriba a la derecha
 * @param estado                estado del cuestionario (en FIN, el estado final)
 * @param mensaje               mensaje a mostrar (vencimientos, finalización), o null
 * @param alertaAuditiva        si la pantalla debe emitir la alerta auditiva
 * @param preguntasSinResponder 6.A: preguntas del bloque sin responder ("Pregunta N")
 * @param bloque                bloque a mostrar cuando el paso es BLOQUE, o null
 */
public record PasoCuestionarioDTO(String paso, String nombreCandidato, ESTADOCUESTIONARIO estado, String mensaje,
                                  boolean alertaAuditiva, List<String> preguntasSinResponder,
                                  BloqueVistaDTO bloque) {

    public static final String INSTRUCCIONES = "INSTRUCCIONES";
    public static final String BLOQUE = "BLOQUE";
    public static final String FIN = "FIN";
}
