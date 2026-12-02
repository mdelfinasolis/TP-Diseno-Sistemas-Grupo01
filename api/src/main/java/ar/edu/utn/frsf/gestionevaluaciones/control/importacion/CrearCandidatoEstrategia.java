package ar.edu.utn.frsf.gestionevaluaciones.control.importacion;

import ar.edu.utn.frsf.gestionevaluaciones.dao.CandidatoDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.CandidatoImportadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Candidato;
import ar.edu.utn.frsf.gestionevaluaciones.entity.TIPOIMPORTACION;

/** El número de candidato no existe: se crea el candidato. */
public class CrearCandidatoEstrategia implements EstrategiaImportacion {

    @Override
    public TIPOIMPORTACION aplicar(CandidatoImportadoDTO registro, Candidato existente, CandidatoDAO candidatoDAO) {
        candidatoDAO.guardar(EstrategiaImportacion.nuevoCandidato(registro));
        return TIPOIMPORTACION.CREADO;
    }
}
