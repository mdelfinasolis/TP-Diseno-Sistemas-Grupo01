package ar.edu.utn.frsf.gestionevaluaciones.boundary;

/** Se pidió un dato que no existe (se responde 404 con el mensaje). */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
