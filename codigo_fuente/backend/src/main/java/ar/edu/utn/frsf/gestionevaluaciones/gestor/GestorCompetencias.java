package ar.edu.utn.frsf.gestionevaluaciones.gestor;

import ar.edu.utn.frsf.gestionevaluaciones.dao.CompetenciaDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CompetenciaListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Competencia;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Gestor de la entidad Competencia. */
@Service
@Transactional(readOnly = true)
public class GestorCompetencias {

    private final CompetenciaDAO competenciaDAO;

    public GestorCompetencias(CompetenciaDAO competenciaDAO) {
        this.competenciaDAO = competenciaDAO;
    }

    /** CU020 / CU021: carga de la lista desplegable de competencias (solo las no eliminadas). */
    public List<CompetenciaListadoDTO> listarCompetencias() {
        return competenciaDAO.buscarTodos().stream()
                .filter(c -> !c.isEliminada())
                .map(this::crearCompetenciaListadoDTO)
                .toList();
    }

    public Competencia obtenerCompetencia(String codigo) {
        return competenciaDAO.buscarPorId(codigo);
    }

    public CompetenciaListadoDTO crearCompetenciaListadoDTO(Competencia competencia) {
        return new CompetenciaListadoDTO(competencia.getCodigo(), competencia.getNombre());
    }
}
