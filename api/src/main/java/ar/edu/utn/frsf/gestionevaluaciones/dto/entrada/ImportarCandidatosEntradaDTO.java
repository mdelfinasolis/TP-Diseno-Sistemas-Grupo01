package ar.edu.utn.frsf.gestionevaluaciones.dto.entrada;

/**
 * CU006: archivo .csv seleccionado por el consultor.
 *
 * @param nombreArchivo nombre del archivo
 * @param contenido     bytes del archivo (UTF-8)
 */
public record ImportarCandidatosEntradaDTO(String nombreArchivo, byte[] contenido) {
}
