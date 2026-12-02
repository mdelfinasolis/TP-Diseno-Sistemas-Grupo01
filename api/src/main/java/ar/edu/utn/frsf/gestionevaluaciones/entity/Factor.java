package ar.edu.utn.frsf.gestionevaluaciones.entity;

import ar.edu.utn.frsf.gestionevaluaciones.interfaces.IAuditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "factor")
public class Factor implements IAuditable {

    @Id
    @Column(name = "codigo_factor", length = 20)
    private String codigo;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "descripcion", length = 500)
    private String descripcion;

    @Column(name = "nro_orden", nullable = false)
    private int nroOrden;

    @Column(name = "eliminado", nullable = false)
    private boolean eliminado;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "codigo_competencia", nullable = false)
    private Competencia competencia;

    public Factor(String codigo, String nombre, String descripcion, int nroOrden, Competencia competencia) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.nroOrden = nroOrden;
        this.competencia = competencia;
    }

    protected Factor() {
    }

    public Competencia getCompetencia() {
        return competencia;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public int getNroOrden() {
        return nroOrden;
    }

    public boolean isEliminado() {
        return eliminado;
    }

    public void setEliminado(boolean eliminado) {
        this.eliminado = eliminado;
    }

    @Override
    public String obtenerTipoEntidad() {
        return "FACTOR";
    }

    @Override
    public String obtenerIdentificador() {
        return codigo;
    }
}
