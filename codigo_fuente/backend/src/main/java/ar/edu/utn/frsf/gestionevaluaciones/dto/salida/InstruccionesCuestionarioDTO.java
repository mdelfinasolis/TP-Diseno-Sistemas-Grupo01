package ar.edu.utn.frsf.gestionevaluaciones.dto.salida;

import java.io.Serializable;
import java.util.List;

/** Instrucciones de CU026 (repositorio de configuraciones) que se muestran antes de comenzar. */
public class InstruccionesCuestionarioDTO implements Serializable {

    private final String nombreCandidato;
    private final String nombrePuesto;
    private final String encabezado;
    private final List<String> items;
    private final String pie;
    private final int tiempoMaximo;

    public InstruccionesCuestionarioDTO(String nombreCandidato, String nombrePuesto, String encabezado,
                                        List<String> items, String pie, int tiempoMaximo) {
        this.nombreCandidato = nombreCandidato;
        this.nombrePuesto = nombrePuesto;
        this.encabezado = encabezado;
        this.items = items != null ? List.copyOf(items) : List.of();
        this.pie = pie;
        this.tiempoMaximo = tiempoMaximo;
    }

    public String getNombreCandidato() {
        return nombreCandidato;
    }

    public String getNombrePuesto() {
        return nombrePuesto;
    }

    public String getEncabezado() {
        return encabezado;
    }

    public List<String> getItems() {
        return items;
    }

    public String getPie() {
        return pie;
    }

    public int getTiempoMaximo() {
        return tiempoMaximo;
    }
}
