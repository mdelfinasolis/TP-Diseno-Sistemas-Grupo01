package ar.edu.utn.frsf.gestionevaluaciones.control.importacion;

import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.CandidatoImportadoDTO;

import java.util.List;

/**
 * CU006: resultado de leer el archivo.
 *
 * @param registros filas válidas, en el orden del archivo
 * @param errores   filas descartadas con el motivo ("Línea N: ...")
 */
public record LecturaCandidatos(List<CandidatoImportadoDTO> registros, List<String> errores) {
}
