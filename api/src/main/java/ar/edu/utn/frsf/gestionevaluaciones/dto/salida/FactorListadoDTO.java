package ar.edu.utn.frsf.gestionevaluaciones.dto.salida;

import java.io.Serializable;

public class FactorListadoDTO implements Serializable {

    private final String codigo;
    private final String nombre;
    private final String competencia;
    private final int nroOrden;

    public FactorListadoDTO(String codigo, String nombre, String competencia, int nroOrden) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.competencia = competencia;
        this.nroOrden = nroOrden;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getCompetencia() {
        return competencia;
    }

    /** Orden del factor dentro de su competencia. */
    public int getNroOrden() {
        return nroOrden;
    }
}
