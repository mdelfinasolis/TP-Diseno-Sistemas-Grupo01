package ar.edu.utn.frsf.gestionevaluaciones.gestor;

import ar.edu.utn.frsf.gestionevaluaciones.dao.EvaluacionDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.EvaluarCandidatosEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroPuestoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.OrdenMeritoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.excel.ArchivoExcelGeneradoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.excel.ExportacionCandidatosExcelDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.excel.ExportarClavesExcelEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CandidatoClaveDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CandidatoOrdenMeritoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.EvaluacionCreadaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.EvaluacionListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.OrdenMeritoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.PuestoListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.PuestoOrdenMeritoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Candidato;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Cuestionario;
import ar.edu.utn.frsf.gestionevaluaciones.entity.DetalleCuestionario;
import ar.edu.utn.frsf.gestionevaluaciones.entity.ESTADOCUESTIONARIO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Evaluacion;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Puesto;
import ar.edu.utn.frsf.gestionevaluaciones.entity.PuestoCompetencia;
import ar.edu.utn.frsf.gestionevaluaciones.entity.ResultadoCompetencia;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Gestor de la entidad Evaluacion. CU025: registra la evaluación con sus cuestionarios y exporta las claves.
 * CU028: resumen de evaluaciones por puesto, evaluaciones de un puesto y orden de mérito (la lógica que antes
 * estaba en el gestor de caso de uso GestorReportes, que se eliminó).
 */
@Service
@Transactional(readOnly = true)
public class GestorEvaluaciones {

    public static final String MENSAJE_SIN_EVALUACIONES = "El puesto seleccionado no posee evaluaciones.";

    private static final DateTimeFormatter FORMATO_NOMBRE_ARCHIVO = DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm");

    /** Orden en que se agrupan los cuestionarios no COMPLETO en el orden de mérito. */
    private static final List<ESTADOCUESTIONARIO> ORDEN_OTROS_ESTADOS = List.of(
            ESTADOCUESTIONARIO.INCOMPLETO,
            ESTADOCUESTIONARIO.EN_PROCESO,
            ESTADOCUESTIONARIO.ACTIVO,
            ESTADOCUESTIONARIO.SIN_CONTESTAR);

    private final EvaluacionDAO evaluacionDAO;
    private final GestorCandidatos gestorCandidatos;
    private final GestorPuestos gestorPuestos;
    private final GestorCuestionarios gestorCuestionarios;

    /** Repositorio de configuraciones: preguntas por bloque que se guardan en cada evaluación. */
    @Value("${app.cuestionario.preguntas-por-bloque}")
    private int preguntasPorBloque;

    public GestorEvaluaciones(EvaluacionDAO evaluacionDAO, GestorCandidatos gestorCandidatos,
                              GestorPuestos gestorPuestos, GestorCuestionarios gestorCuestionarios) {
        this.evaluacionDAO = evaluacionDAO;
        this.gestorCandidatos = gestorCandidatos;
        this.gestorPuestos = gestorPuestos;
        this.gestorCuestionarios = gestorCuestionarios;
    }

    public List<Evaluacion> buscarPorPuesto(String codigoPuesto) {
        return evaluacionDAO.buscarPorPuesto(codigoPuesto);
    }

    // =====================================================================
    // CU025 - Evaluar candidatos
    // =====================================================================

    /**
     * CU025 paso 13: crea la evaluación y un cuestionario ACTIVO por candidato con la clave mostrada.
     * Vuelve a verificar que ningún candidato tenga un cuestionario activo y que las claves sigan libres.
     */
    @Transactional
    public EvaluacionCreadaDTO evaluarCandidatos(EvaluarCandidatosEntradaDTO datos) {
        if (datos.getCandidatos().isEmpty()) {
            throw new IllegalArgumentException("Se debe seleccionar al menos un candidato.");
        }
        List<Integer> nrosCandidatos = datos.getCandidatos().stream().map(CandidatoClaveDTO::getNroCandidato).toList();
        if (!gestorCuestionarios.verificarCuestionariosActivos(nrosCandidatos).isEmpty()) {
            // Un candidato puede tener un solo cuestionario activo (otro consultor pudo evaluarlo mientras tanto)
            throw new IllegalStateException("Hay candidatos con cuestionarios activos o en proceso");
        }
        Set<String> claves = new HashSet<>();
        for (CandidatoClaveDTO candidatoClave : datos.getCandidatos()) {
            if (!claves.add(candidatoClave.getClaveIngreso())
                    || !gestorCuestionarios.claveDisponible(candidatoClave.getClaveIngreso())) {
                throw new IllegalArgumentException("La clave de ingreso de " + candidatoClave.getApellido()
                        + " no es válida o ya está en uso.");
            }
        }

        Puesto puesto = gestorPuestos.obtenerPuesto(datos.getCodigoPuesto());
        if (puesto == null || puesto.isEliminado()) {
            throw new IllegalArgumentException("Se debe seleccionar al menos una función o puesto.");
        }
        int cantPreguntasPorBloque = datos.getCantPreguntasPorBloque() > 0
                ? datos.getCantPreguntasPorBloque() : preguntasPorBloque;
        Evaluacion evaluacion = new Evaluacion(puesto, LocalDate.now(), cantPreguntasPorBloque);
        evaluacionDAO.guardar(evaluacion);

        for (CandidatoClaveDTO candidatoClave : datos.getCandidatos()) {
            Candidato candidato = gestorCandidatos.obtenerCandidato(candidatoClave.getNroCandidato());
            Cuestionario cuestionario = gestorCuestionarios.generarCuestionario(
                    evaluacion, candidato, candidatoClave.getClaveIngreso());
            evaluacion.getCuestionarios().add(cuestionario);
        }
        return crearEvaluacionCreadaDTO(evaluacion);
    }

    /** CU025 pasos 15-17: candidatos y claves leídos de los cuestionarios persistidos de la evaluación. */
    public ExportacionCandidatosExcelDTO exportarCandidatosConClaves(ExportarClavesExcelEntradaDTO datos) {
        Evaluacion evaluacion = evaluacionDAO.buscarPorId(datos.getIdEvaluacion());
        if (evaluacion == null) {
            throw new IllegalArgumentException("No existe la evaluación " + datos.getIdEvaluacion());
        }
        List<CandidatoClaveDTO> candidatos = gestorCuestionarios.buscarPorEvaluacion(datos.getIdEvaluacion()).stream()
                .map(gestorCuestionarios::crearCandidatoClaveDTO)
                .sorted(Comparator.comparing(CandidatoClaveDTO::getApellido).thenComparing(CandidatoClaveDTO::getNombre))
                .toList();

        String nombreArchivo = datos.getNombreArchivo();
        if (nombreArchivo == null || nombreArchivo.isBlank()) {
            nombreArchivo = nombreArchivoPorDefecto(evaluacion);
        }
        nombreArchivo = normalizarNombreArchivo(nombreArchivo);

        ArchivoExcelGeneradoDTO archivo = new ArchivoExcelGeneradoDTO(nombreArchivo, datos.getRutaDestino(),
                LocalDateTime.now(), candidatos.size(), "Archivo generado con " + candidatos.size() + " candidatos.");
        return new ExportacionCandidatosExcelDTO(archivo, candidatos);
    }

    // =====================================================================
    // CU028 - Emitir orden de mérito
    // =====================================================================

    /**
     * Busca los puestos y, por cada uno, calcula la cantidad de candidatos evaluados
     * y la cantidad de cuestionarios COMPLETO.
     */
    public List<PuestoOrdenMeritoDTO> buscarPuestosOrdenMerito(FiltroPuestoEntradaDTO filtros) {
        List<PuestoOrdenMeritoDTO> resultado = new ArrayList<>();
        for (PuestoListadoDTO puesto : gestorPuestos.buscarPuestos(filtros)) {
            Set<Integer> candidatos = new HashSet<>();
            int evaluacionesCompletas = 0;
            for (Evaluacion evaluacion : buscarPorPuesto(puesto.getCodigo())) {
                for (Cuestionario cuestionario : gestorCuestionarios.buscarPorEvaluacion(evaluacion.getId())) {
                    candidatos.add(cuestionario.getCandidato().getNroCandidato());
                    if (cuestionario.getDetalle().getEstado() == ESTADOCUESTIONARIO.COMPLETO) {
                        evaluacionesCompletas++;
                    }
                }
            }
            resultado.add(crearPuestoOrdenMeritoDTO(puesto, candidatos.size(), evaluacionesCompletas));
        }
        return resultado;
    }

    /** Evaluaciones del puesto seleccionado, con su cantidad de candidatos (Evaluacion.getCantidadCandidatos()). */
    public List<EvaluacionListadoDTO> listarEvaluacionesPuesto(String codigoPuesto) {
        return buscarPorPuesto(codigoPuesto).stream()
                .map(this::crearEvaluacionListadoDTO)
                .toList();
    }

    /**
     * Orden de mérito de las evaluaciones elegidas (o de TODAS):
     * 1) COMPLETO que cumple todos los mínimos, por puntaje descendente;
     * 2) COMPLETO que no cumple algún mínimo, por puntaje descendente;
     * 3) el resto, agrupado por estado. Desempate: apellido y nombre.
     */
    public OrdenMeritoDTO emitirOrdenMerito(OrdenMeritoEntradaDTO datos) {
        Puesto puesto = gestorPuestos.obtenerPuesto(datos.getCodigoPuesto());
        if (puesto == null) {
            throw new IllegalArgumentException("No existe el puesto " + datos.getCodigoPuesto());
        }

        // De PuestoCompetencia se obtienen las ponderaciones mínimas exigidas para cada competencia.
        Map<String, Integer> minimos = new HashMap<>();
        for (PuestoCompetencia pc : puesto.getCompetencias()) {
            minimos.put(pc.getCompetencia().getCodigo(), pc.getPonderacionMinima());
        }

        List<Integer> idsEvaluaciones;
        if (datos.isTodasLasEvaluaciones()) {
            idsEvaluaciones = buscarPorPuesto(datos.getCodigoPuesto()).stream().map(Evaluacion::getId).toList();
        } else {
            idsEvaluaciones = datos.getIdsEvaluaciones();
        }
        if (idsEvaluaciones == null || idsEvaluaciones.isEmpty()) {
            throw new IllegalArgumentException("Debe seleccionar al menos una evaluación.");
        }

        List<CandidatoOrdenMeritoDTO> candidatos = new ArrayList<>();
        for (Integer idEvaluacion : idsEvaluaciones) {
            for (Cuestionario cuestionario : gestorCuestionarios.buscarPorEvaluacion(idEvaluacion)) {
                candidatos.add(crearCandidatoOrdenMeritoDTO(cuestionario, minimos));
            }
        }
        candidatos.sort(comparadorOrdenMerito());
        return crearOrdenMeritoDTO(puesto, candidatos);
    }

    /** Puntaje = suma de los ResultadoCompetencia de las competencias requeridas por el puesto. */
    private double calcularPuntaje(List<ResultadoCompetencia> resultados, Map<String, Integer> minimos) {
        return resultados.stream()
                .filter(r -> minimos.containsKey(r.getCompetencia().getCodigo()))
                .mapToDouble(ResultadoCompetencia::getTotal)
                .sum();
    }

    /** Cumple si tiene resultado para cada competencia del puesto y en todas alcanza la ponderación mínima. */
    private boolean cumpleTodosLosMinimos(List<ResultadoCompetencia> resultados, Map<String, Integer> minimos) {
        Map<String, Double> totales = new HashMap<>();
        for (ResultadoCompetencia r : resultados) {
            totales.put(r.getCompetencia().getCodigo(), r.getTotal());
        }
        return minimos.entrySet().stream()
                .allMatch(m -> totales.containsKey(m.getKey()) && totales.get(m.getKey()) >= m.getValue());
    }

    private Comparator<CandidatoOrdenMeritoDTO> comparadorOrdenMerito() {
        return Comparator
                .comparingInt(GestorEvaluaciones::grupo)
                .thenComparing(c -> c.getPuntajeObtenido() == null ? 0.0 : c.getPuntajeObtenido(),
                        Comparator.reverseOrder())
                .thenComparingInt(c -> ORDEN_OTROS_ESTADOS.indexOf(c.getEstadoCuestionario()))
                .thenComparing(CandidatoOrdenMeritoDTO::getApellido)
                .thenComparing(CandidatoOrdenMeritoDTO::getNombre);
    }

    private static int grupo(CandidatoOrdenMeritoDTO c) {
        if (c.getEstadoCuestionario() != ESTADOCUESTIONARIO.COMPLETO) {
            return 2;
        }
        return c.isCumpleMinimos() ? 0 : 1;
    }

    // =====================================================================
    // Creación de DTOs a partir de la entidad
    // =====================================================================

    public EvaluacionCreadaDTO crearEvaluacionCreadaDTO(Evaluacion evaluacion) {
        return new EvaluacionCreadaDTO(evaluacion.getId(), nombreArchivoPorDefecto(evaluacion));
    }

    public EvaluacionListadoDTO crearEvaluacionListadoDTO(Evaluacion evaluacion) {
        return new EvaluacionListadoDTO(evaluacion.getId(), evaluacion.getFechaCreacion(),
                evaluacion.getCantidadCandidatos());
    }

    public PuestoOrdenMeritoDTO crearPuestoOrdenMeritoDTO(PuestoListadoDTO puesto, int cantidadCandidatos,
                                                          int evaluacionesCompletas) {
        return new PuestoOrdenMeritoDTO(puesto.getCodigo(), puesto.getNombre(), puesto.getEmpresa(),
                cantidadCandidatos, evaluacionesCompletas);
    }

    /** Fila del orden de mérito: el puntaje y si cumple los mínimos solo se calculan para cuestionarios COMPLETO. */
    public CandidatoOrdenMeritoDTO crearCandidatoOrdenMeritoDTO(Cuestionario cuestionario, Map<String, Integer> minimos) {
        Candidato candidato = cuestionario.getCandidato();
        DetalleCuestionario detalle = cuestionario.getDetalle();
        ESTADOCUESTIONARIO estado = detalle.getEstado();
        Double puntaje = null;
        boolean cumpleMinimos = false;
        if (estado == ESTADOCUESTIONARIO.COMPLETO) {
            List<ResultadoCompetencia> resultados = cuestionario.getResultadosCompetencia();
            puntaje = calcularPuntaje(resultados, minimos);
            cumpleMinimos = cumpleTodosLosMinimos(resultados, minimos);
        }
        return new CandidatoOrdenMeritoDTO(candidato.getTipoDocumento(), candidato.getNroDocumento(),
                candidato.getApellido(), candidato.getNombre(), estado, puntaje, detalle.getFechaInicio(),
                detalle.getFechaFin(), detalle.getUltimoIngreso(), detalle.getCantidadAccesos(), cumpleMinimos);
    }

    public OrdenMeritoDTO crearOrdenMeritoDTO(Puesto puesto, List<CandidatoOrdenMeritoDTO> candidatos) {
        return new OrdenMeritoDTO(puesto.getCodigo(), puesto.getNombre(), puesto.getEmpresa().getNombre(),
                LocalDateTime.now(), candidatos);
    }

    // =====================================================================
    // Auxiliares
    // =====================================================================

    /** aaaa-mm-dd-hh-mm-NombreFunción.xls */
    private static String nombreArchivoPorDefecto(Evaluacion evaluacion) {
        return LocalDateTime.now().format(FORMATO_NOMBRE_ARCHIVO) + "-" + evaluacion.getPuesto().getNombre() + ".xls";
    }

    /** Quita caracteres no válidos en nombres de archivo y asegura la extensión .xls. */
    private static String normalizarNombreArchivo(String nombre) {
        String limpio = nombre.trim().replaceAll("[\\\\/:*?\"<>|]", "");
        if (limpio.toLowerCase().endsWith(".xls")) {
            limpio = limpio.substring(0, limpio.length() - 4);
        }
        return limpio + ".xls";
    }
}
