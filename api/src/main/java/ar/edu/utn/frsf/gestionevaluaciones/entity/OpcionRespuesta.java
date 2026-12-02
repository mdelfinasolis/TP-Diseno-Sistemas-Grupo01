package ar.edu.utn.frsf.gestionevaluaciones.entity;

import ar.edu.utn.frsf.gestionevaluaciones.interfaces.IAuditable;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "opcion_respuesta")
public class OpcionRespuesta implements IAuditable {

    @Id
    @Column(name = "nombre_opcion_respuesta", length = 100)
    private String nombre;

    @Column(name = "descripcion", length = 500)
    private String descripcion;

    @Column(name = "eliminada", nullable = false)
    private boolean eliminada;

    /** OpcionRespuesta "1" *-- "2..*" ItemOpcion : define */
    @OneToMany(mappedBy = "opcionRespuesta", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orden")
    private List<ItemOpcion> items = new ArrayList<>();

    public OpcionRespuesta(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    /** CU029: agrega un ítem con su orden de visualización y descripción. */
    public void agregarItem(int orden, String descripcion) {
        items.add(new ItemOpcion(this, orden, descripcion));
    }

    protected OpcionRespuesta() {
    }

    public ItemOpcion getItem(int orden) {
        return items.stream().filter(i -> i.getOrden() == orden).findFirst().orElse(null);
    }

    public List<ItemOpcion> getItems() {
        return items;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public boolean isEliminada() {
        return eliminada;
    }

    public void setEliminada(boolean eliminada) {
        this.eliminada = eliminada;
    }

    @Override
    public String obtenerTipoEntidad() {
        return "OPCION_RESPUESTA";
    }

    @Override
    public String obtenerIdentificador() {
        return nombre;
    }
}
