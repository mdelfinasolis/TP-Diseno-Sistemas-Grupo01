package ar.edu.utn.frsf.gestionevaluaciones.dto.entrada;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** CU025: números de los candidatos a evaluar (para generar sus claves de ingreso). */
public class SeleccionCandidatosEntradaDTO implements Serializable {

    private List<Integer> nrosCandidatos = new ArrayList<>();

    public SeleccionCandidatosEntradaDTO() {
    }

    public SeleccionCandidatosEntradaDTO(List<Integer> nrosCandidatos) {
        setNrosCandidatos(nrosCandidatos);
    }

    public List<Integer> getNrosCandidatos() {
        return nrosCandidatos;
    }

    public void setNrosCandidatos(List<Integer> nrosCandidatos) {
        this.nrosCandidatos = nrosCandidatos != null ? nrosCandidatos : new ArrayList<>();
    }
}
