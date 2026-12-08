package ar.edu.utn.frsf.gestionevaluaciones.control.importacion;

import ar.edu.utn.frsf.gestionevaluaciones.dao.CandidatoDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.CandidatoImportadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Candidato;
import ar.edu.utn.frsf.gestionevaluaciones.entity.TIPOIMPORTACION;

/**
 * Patrón Strategy (CU006): acción que se aplica a una fila del archivo de candidatos.
 * GestorCandidatos elige la estrategia según la fila (crear, actualizar o eliminar).
 */
public interface EstrategiaImportacion {

    /**
     * Aplica la fila al candidato.
     *
     * @param registro     fila del archivo
     * @param existente    candidato con ese número, o null si no existe
     * @param candidatoDAO DAO con el que se persiste el cambio
     * @return qué se hizo, para la estadística
     */
    TIPOIMPORTACION aplicar(CandidatoImportadoDTO registro, Candidato existente, CandidatoDAO candidatoDAO);

    /** Crea un candidato con los datos de la fila. */
    static Candidato nuevoCandidato(CandidatoImportadoDTO r) {
        return new Candidato(r.nroCandidato(), r.nombre(), r.apellido(), r.tipoDocumento(), r.nroDocumento(),
                r.fechaNacimiento(), r.genero(), r.nacionalidad(), r.email(), r.escolaridad());
    }
}
