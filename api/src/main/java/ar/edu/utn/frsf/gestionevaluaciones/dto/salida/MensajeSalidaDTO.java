package ar.edu.utn.frsf.gestionevaluaciones.dto.salida;

import java.io.Serializable;
import java.util.List;

/**
 * Resultado de una operación: tipo EXITO o ERROR, con la lista de errores si corresponde.
 * Para armarlo paso a paso se usa {@link MensajeSalidaBuilder}.
 */
public class MensajeSalidaDTO implements Serializable {

    public static final String EXITO = "EXITO";
    public static final String ERROR = "ERROR";

    private final String tipo;
    private final String titulo;
    private final String descripcion;
    private final List<String> errores;
    private final String campoConFoco;

    public MensajeSalidaDTO(String tipo, String titulo, String descripcion, List<String> errores) {
        this(tipo, titulo, descripcion, errores, null);
    }

    public MensajeSalidaDTO(String tipo, String titulo, String descripcion, List<String> errores, String campoConFoco) {
        this.tipo = tipo;
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.errores = errores != null ? List.copyOf(errores) : List.of();
        this.campoConFoco = campoConFoco;
    }

    public String getTipo() {
        return tipo;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public List<String> getErrores() {
        return errores;
    }

    /** Campo de la pantalla que debe recibir el foco tras el error (por ejemplo "nombre"), o null. */
    public String getCampoConFoco() {
        return campoConFoco;
    }

    /** @return true si el mensaje informa errores */
    public boolean esError() {
        return ERROR.equals(tipo);
    }
}
