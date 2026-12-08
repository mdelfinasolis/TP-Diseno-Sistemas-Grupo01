package ar.edu.utn.frsf.gestionevaluaciones.control.importacion;

import ar.edu.utn.frsf.gestionevaluaciones.dao.CandidatoDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.CandidatoImportadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Candidato;
import ar.edu.utn.frsf.gestionevaluaciones.entity.TIPOIMPORTACION;

/**
 * La fila indica Eliminado = True: baja lógica del candidato. Si todavía no existía, se registra
 * igualmente (ya eliminado) para conservar su número.
 */
public class EliminarCandidatoEstrategia implements EstrategiaImportacion {

    @Override
    public TIPOIMPORTACION aplicar(CandidatoImportadoDTO registro, Candidato existente, CandidatoDAO candidatoDAO) {
        if (existente == null) {
            candidatoDAO.guardar(EstrategiaImportacion.nuevoCandidato(registro));
        }
        candidatoDAO.eliminarLogico(registro.nroCandidato());
        return TIPOIMPORTACION.ELIMINADO;
    }
}
