package ar.edu.utn.frsf.gestionevaluaciones.dto.salida;

import java.io.Serializable;
import java.util.List;

/** Pregunta de un bloque de CU026 con las opciones (ítems) de su opción de respuesta. */
public class PreguntaCuestionarioDTO implements Serializable {

    private final String codigoPregunta;
    private final String enunciado;
    private final List<OpcionCuestionarioDTO> opciones;

    public PreguntaCuestionarioDTO(String codigoPregunta, String enunciado, List<OpcionCuestionarioDTO> opciones) {
        this.codigoPregunta = codigoPregunta;
        this.enunciado = enunciado;
        this.opciones = opciones != null ? List.copyOf(opciones) : List.of();
    }

    public String getCodigoPregunta() {
        return codigoPregunta;
    }

    public String getEnunciado() {
        return enunciado;
    }

    public List<OpcionCuestionarioDTO> getOpciones() {
        return opciones;
    }
}
