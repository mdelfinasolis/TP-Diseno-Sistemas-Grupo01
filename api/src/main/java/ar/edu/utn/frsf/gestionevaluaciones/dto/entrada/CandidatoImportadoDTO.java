package ar.edu.utn.frsf.gestionevaluaciones.dto.entrada;

import ar.edu.utn.frsf.gestionevaluaciones.entity.GENERO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.TIPODOCUMENTO;

import java.time.LocalDate;

/**
 * CU006: una fila del archivo de candidatos ya interpretada.
 *
 * @param nroLinea        número de línea en el archivo (para informar errores)
 * @param nroCandidato    número de candidato (clave única de cada fila)
 * @param apellido        apellido
 * @param nombre          nombre
 * @param nroDocumento    número de documento
 * @param tipoDocumento   DNI, LE, LC o PP
 * @param fechaNacimiento fecha de nacimiento
 * @param genero          H o M
 * @param nacionalidad    nacionalidad
 * @param email           correo electrónico
 * @param escolaridad     escolaridad
 * @param eliminado       si el candidato fue eliminado en el sistema de origen
 */
public record CandidatoImportadoDTO(int nroLinea, int nroCandidato, String apellido, String nombre,
                                    String nroDocumento, TIPODOCUMENTO tipoDocumento, LocalDate fechaNacimiento,
                                    GENERO genero, String nacionalidad, String email, String escolaridad,
                                    boolean eliminado) {
}
