package ar.edu.utn.frsf.gestionevaluaciones.gestor;

import ar.edu.utn.frsf.gestionevaluaciones.dao.CandidatoDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroCandidatoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.LoginCandidatoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CandidatoClaveDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CandidatoEvaluadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Candidato;
import ar.edu.utn.frsf.gestionevaluaciones.entity.TIPODOCUMENTO;
import ar.edu.utn.frsf.gestionevaluaciones.interfaces.IAutenticable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Gestor de la entidad Candidato: búsqueda (CU025), autenticación (CU001 3.A) y armado de sus DTOs. */
@Service
@Transactional(readOnly = true)
public class GestorCandidatos {

    private final CandidatoDAO candidatoDAO;

    public GestorCandidatos(CandidatoDAO candidatoDAO) {
        this.candidatoDAO = candidatoDAO;
    }

    /** CU025: búsqueda de candidatos (sin filtros devuelve todos los no eliminados). */
    public List<CandidatoEvaluadoDTO> buscarCandidatos(FiltroCandidatoEntradaDTO filtros) {
        return candidatoDAO.buscarPorFiltros(filtros.getApellido(), filtros.getNombre(), filtros.getNroCandidato())
                .stream()
                .map(this::crearCandidatoEvaluadoDTO)
                .toList();
    }

    /** CU001 3.A.2: existe el candidato y la clave es la de uno de sus cuestionarios activos o en proceso. */
    public boolean autenticarCandidato(LoginCandidatoEntradaDTO datos) {
        Candidato candidato = obtenerPorDocumento(datos.getTipoDocumento(), datos.getNroDocumento());
        if (candidato == null) {
            return false;
        }
        IAutenticable autenticable = candidato;
        return autenticable.validarCredenciales(datos.getClaveIngreso());
    }

    public Candidato obtenerCandidato(int nroCandidato) {
        return candidatoDAO.buscarPorId(nroCandidato);
    }

    /** Candidato (no eliminado) con ese tipo y número de documento, o null. */
    public Candidato obtenerPorDocumento(TIPODOCUMENTO tipo, String nroDocumento) {
        if (tipo == null || nroDocumento == null || nroDocumento.isBlank()) {
            return null;
        }
        Candidato candidato = candidatoDAO.buscarPorTipoYNroDocumento(tipo, nroDocumento.trim().toUpperCase());
        return candidato == null || candidato.isEliminado() ? null : candidato;
    }

    // =====================================================================
    // Creación de DTOs a partir de la entidad
    // =====================================================================

    public CandidatoEvaluadoDTO crearCandidatoEvaluadoDTO(Candidato candidato) {
        return new CandidatoEvaluadoDTO(candidato.getApellido(), candidato.getNombre(), candidato.getTipoDocumento(),
                candidato.getNroDocumento(), candidato.getNroCandidato(), null);
    }

    public CandidatoClaveDTO crearCandidatoClaveDTO(Candidato candidato, String claveIngreso) {
        return new CandidatoClaveDTO(candidato.getNroCandidato(), candidato.getApellido(), candidato.getNombre(),
                candidato.getTipoDocumento(), candidato.getNroDocumento(), claveIngreso);
    }
}
