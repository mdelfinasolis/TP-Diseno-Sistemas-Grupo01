package ar.edu.utn.frsf.gestionevaluaciones.entity;

import ar.edu.utn.frsf.gestionevaluaciones.interfaces.IAuditable;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "pregunta")
public class Pregunta implements IAuditable {

    @Id
    @Column(name = "codigo_pregunta", length = 20)
    private String codigo;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "enunciado", nullable = false, length = 500)
    private String enunciado;

    @Column(name = "descripcion", length = 500)
    private String descripcion;

    @Column(name = "eliminada", nullable = false)
    private boolean eliminada;

    /** Factor "1" *-- "0..*" Pregunta : contiene */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "codigo_factor", nullable = false)
    private Factor factor;

    /** Pregunta "0..*" --> "1" OpcionRespuesta : usa */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nombre_opcion_respuesta", nullable = false)
    private OpcionRespuesta opcionRespuesta;

    /** (Pregunta, ItemOpcion) .. PreguntaItemPonderacion */
    @OneToMany(mappedBy = "pregunta", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PreguntaItemPonderacion> ponderaciones = new ArrayList<>();

    /** Ponderaciones quitadas por limpiarPonderaciones que todavía pueden reutilizarse. */
    @Transient
    private List<PreguntaItemPonderacion> ponderacionesAnteriores = new ArrayList<>();

    /** CU022: actualiza los datos editables de la pregunta. */
    public void actualizarDatos(String nombre, String enunciado, String descripcion, OpcionRespuesta opcionRespuesta) {
        this.nombre = nombre;
        this.enunciado = enunciado;
        this.descripcion = descripcion;
        this.opcionRespuesta = opcionRespuesta;
    }

    /** CU022: quita las ponderaciones para volver a cargarlas con agregarPonderacion. */
    public void limpiarPonderaciones() {
        ponderacionesAnteriores = new ArrayList<>(ponderaciones);
        ponderaciones.clear();
    }

    private static boolean mismoItem(ItemOpcion a, ItemOpcion b) {
        return a.getOrden() == b.getOrden()
                && a.getOpcionRespuesta().getNombre().equals(b.getOpcionRespuesta().getNombre());
    }

    protected Pregunta() {
    }

    /**
     * Agrega la ponderación de un ítem. Si la pregunta ya tenía una ponderación para ese ítem
     * (antes de limpiarPonderaciones), se reutiliza actualizando su valor.
     */
    public void agregarPonderacion(PreguntaItemPonderacion ponderacion) {
        PreguntaItemPonderacion anterior = ponderacionesAnteriores.stream()
                .filter(p -> mismoItem(p.getItem(), ponderacion.getItem()))
                .findFirst()
                .orElse(null);
        if (anterior != null) {
            anterior.setPonderacion(ponderacion.getPonderacion());
            ponderacionesAnteriores.remove(anterior);
            ponderaciones.add(anterior);
        } else {
            ponderaciones.add(ponderacion);
        }
    }

    /** Ponderación que otorga el ítem elegido para esta pregunta (0 si el ítem no tiene ponderación). */
    public double getPonderacion(ItemOpcion item) {
        return ponderaciones.stream()
                .filter(p -> p.getItem().getOrden() == item.getOrden()
                        && p.getItem().getOpcionRespuesta().getNombre().equals(item.getOpcionRespuesta().getNombre()))
                .mapToDouble(PreguntaItemPonderacion::getPonderacion)
                .findFirst()
                .orElse(0.0);
    }

    public List<PreguntaItemPonderacion> getPonderaciones() {
        return ponderaciones;
    }

    /**
     * El código no se ingresa en la pantalla de alta (el constructor del diagrama no lo recibe):
     * lo asigna PreguntaDAO al guardar.
     */
    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public Pregunta(String nombre, String enunciado, String descripcion, Factor factor, OpcionRespuesta opcionRespuesta) {
        this.nombre = nombre;
        this.enunciado = enunciado;
        this.descripcion = descripcion;
        this.factor = factor;
        this.opcionRespuesta = opcionRespuesta;
    }

    public Factor getFactor() {
        return factor;
    }

    public OpcionRespuesta getOpcionRespuesta() {
        return opcionRespuesta;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getEnunciado() {
        return enunciado;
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
        return "PREGUNTA";
    }

    @Override
    public String obtenerIdentificador() {
        return codigo;
    }
}
