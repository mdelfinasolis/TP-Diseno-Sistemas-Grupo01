package ar.edu.utn.frsf.gestionevaluaciones.dto.salida;

import java.util.List;

/**
 * CU006: estadística de la importación.
 *
 * @param candidatosCreados      candidatos nuevos
 * @param candidatosActualizados candidatos existentes actualizados
 * @param candidatosEliminados   candidatos marcados como eliminados
 * @param errores                líneas que no se importaron y el motivo
 */
public record ResultadoImportacionDTO(int candidatosCreados, int candidatosActualizados, int candidatosEliminados,
                                      List<String> errores) {

    public ResultadoImportacionDTO {
        errores = errores == null ? List.of() : List.copyOf(errores);
    }
}
