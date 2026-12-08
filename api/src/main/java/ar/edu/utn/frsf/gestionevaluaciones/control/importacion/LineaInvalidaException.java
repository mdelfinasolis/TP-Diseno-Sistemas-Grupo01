package ar.edu.utn.frsf.gestionevaluaciones.control.importacion;

/** CU006: una fila del archivo tiene un dato inválido; la fila no se importa. */
public class LineaInvalidaException extends RuntimeException {

    public LineaInvalidaException(String mensaje) {
        super(mensaje);
    }
}
