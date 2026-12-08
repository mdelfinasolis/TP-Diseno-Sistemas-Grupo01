package ar.edu.utn.frsf.gestionevaluaciones.control.importacion;

/** CU006: el archivo no tiene el formato esperado (encabezado o columnas). */
public class ArchivoInvalidoException extends RuntimeException {

    public ArchivoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
