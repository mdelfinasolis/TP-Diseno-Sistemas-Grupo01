package ar.edu.utn.frsf.gestionevaluaciones.control.importacion;

import ar.edu.utn.frsf.gestionevaluaciones.dao.CandidatoDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.CandidatoImportadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Candidato;
import ar.edu.utn.frsf.gestionevaluaciones.entity.TIPOIMPORTACION;

/** El número de candidato ya existe: se actualizan sus datos. */
public class ActualizarCandidatoEstrategia implements EstrategiaImportacion {

    @Override
    public TIPOIMPORTACION aplicar(CandidatoImportadoDTO r, Candidato existente, CandidatoDAO candidatoDAO) {
        existente.actualizarDatos(r.nombre(), r.apellido(), r.tipoDocumento(), r.nroDocumento(), r.fechaNacimiento(),
                r.genero(), r.nacionalidad(), r.email(), r.escolaridad());
        candidatoDAO.modificar(existente);
        return TIPOIMPORTACION.ACTUALIZADO;
    }
}
