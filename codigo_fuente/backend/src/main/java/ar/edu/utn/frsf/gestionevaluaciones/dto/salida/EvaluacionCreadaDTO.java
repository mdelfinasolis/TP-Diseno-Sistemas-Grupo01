package ar.edu.utn.frsf.gestionevaluaciones.dto.salida;

import java.io.Serializable;

/** CU025 paso 13: evaluación registrada y nombre de archivo sugerido para exportar (aaaa-mm-dd-hh-mm-Función.xls). */
public class EvaluacionCreadaDTO implements Serializable {

    private final int idEvaluacion;
    private final String nombreArchivo;

    public EvaluacionCreadaDTO(int idEvaluacion, String nombreArchivo) {
        this.idEvaluacion = idEvaluacion;
        this.nombreArchivo = nombreArchivo;
    }

    public int getIdEvaluacion() {
        return idEvaluacion;
    }

    public String getNombreArchivo() {
        return nombreArchivo;
    }
}
