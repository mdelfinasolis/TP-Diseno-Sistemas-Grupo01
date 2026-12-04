package ar.edu.utn.frsf.gestionevaluaciones.gestor;

import ar.edu.utn.frsf.gestionevaluaciones.dao.PuestoDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroFactorEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroPuestoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CompetenciaRequeridaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.FactorListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.PuestoListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Puesto;
import ar.edu.utn.frsf.gestionevaluaciones.entity.PuestoCompetencia;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Gestor de la entidad Puesto (función): búsqueda (CU025, CU028) y competencias requeridas (CU025). */
@Service
@Transactional(readOnly = true)
public class GestorPuestos {

    private static final int MINIMO_PREGUNTAS_POR_FACTOR = 2;

    private final PuestoDAO puestoDAO;
    private final GestorFactores gestorFactores;
    private final GestorPreguntas gestorPreguntas;

    public GestorPuestos(PuestoDAO puestoDAO, GestorFactores gestorFactores, GestorPreguntas gestorPreguntas) {
        this.puestoDAO = puestoDAO;
        this.gestorFactores = gestorFactores;
        this.gestorPreguntas = gestorPreguntas;
    }

    /**
     * Puestos no eliminados que cumplen los filtros (sin filtros, todos), ordenados por código.
     * CU025 paso 7 (funciones a evaluar) y CU028 (lista desplegable y búsqueda de puestos).
     */
    public List<PuestoListadoDTO> buscarPuestos(FiltroPuestoEntradaDTO filtros) {
        return puestoDAO.buscarPorFiltros(filtros.getCodigo(), filtros.getNombre(), filtros.getEmpresa()).stream()
                .map(this::crearPuestoListadoDTO)
                .toList();
    }

    public Puesto obtenerPuesto(String codigo) {
        return puestoDAO.buscarPorId(codigo);
    }

    /**
     * CU025 paso 9: competencias requeridas por el puesto con su ponderación mínima, indicando si cada una
     * puede evaluarse: lo es si tiene AL MENOS UN factor con 2 o más preguntas (enunciado, CU025 9.A).
     */
    public List<CompetenciaRequeridaDTO> listarCompetenciasRequeridas(String codigoPuesto) {
        Puesto puesto = puestoDAO.buscarPorId(codigoPuesto);
        if (puesto == null) {
            return List.of();
        }
        return puesto.getCompetencias().stream()
                .map(this::crearCompetenciaRequeridaDTO)
                .sorted(Comparator.comparing(CompetenciaRequeridaDTO::getCompetencia))
                .toList();
    }

    private boolean esEvaluable(String codigoCompetencia) {
        List<FactorListadoDTO> factores = gestorFactores.buscarFactores(new FiltroFactorEntradaDTO(codigoCompetencia, ""));
        List<String> codigosFactor = factores.stream().map(FactorListadoDTO::getCodigo).toList();
        Map<String, Integer> cantidades = gestorPreguntas.contarPreguntasPorFactor(codigosFactor);
        return codigosFactor.stream()
                .anyMatch(codigo -> cantidades.getOrDefault(codigo, 0) >= MINIMO_PREGUNTAS_POR_FACTOR);
    }

    // =====================================================================
    // Creación de DTOs a partir de la entidad
    // =====================================================================

    public PuestoListadoDTO crearPuestoListadoDTO(Puesto puesto) {
        return new PuestoListadoDTO(puesto.getCodigo(), puesto.getNombre(), puesto.getEmpresa().getNombre());
    }

    public CompetenciaRequeridaDTO crearCompetenciaRequeridaDTO(PuestoCompetencia puestoCompetencia) {
        String codigoCompetencia = puestoCompetencia.getCompetencia().getCodigo();
        return new CompetenciaRequeridaDTO(codigoCompetencia, puestoCompetencia.getCompetencia().getNombre(),
                puestoCompetencia.getPonderacionMinima(), esEvaluable(codigoCompetencia));
    }
}
