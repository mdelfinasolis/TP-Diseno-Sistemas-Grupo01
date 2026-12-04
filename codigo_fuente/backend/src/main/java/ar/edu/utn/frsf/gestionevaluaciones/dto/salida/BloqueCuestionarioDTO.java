package ar.edu.utn.frsf.gestionevaluaciones.dto.salida;

import java.io.Serializable;
import java.util.List;

/** Bloque (paso del wizard) de CU026 con sus preguntas y opciones, y el tiempo que le queda al candidato. */
public class BloqueCuestionarioDTO implements Serializable {

    private final int nroBloque;
    private final int cantidadBloques;
    private final int segundosRestantes;
    private final List<PreguntaCuestionarioDTO> preguntas;

    public BloqueCuestionarioDTO(int nroBloque, int cantidadBloques, int segundosRestantes,
                                 List<PreguntaCuestionarioDTO> preguntas) {
        this.nroBloque = nroBloque;
        this.cantidadBloques = cantidadBloques;
        this.segundosRestantes = segundosRestantes;
        this.preguntas = preguntas != null ? List.copyOf(preguntas) : List.of();
    }

    public int getNroBloque() {
        return nroBloque;
    }

    public int getCantidadBloques() {
        return cantidadBloques;
    }

    public int getSegundosRestantes() {
        return segundosRestantes;
    }

    public int getCantidadPreguntas() {
        return preguntas.size();
    }

    public boolean isUltimoBloque() {
        return nroBloque >= cantidadBloques;
    }

    public List<PreguntaCuestionarioDTO> getPreguntas() {
        return preguntas;
    }
}
