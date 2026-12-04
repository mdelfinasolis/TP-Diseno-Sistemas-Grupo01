package ar.edu.utn.frsf.gestionevaluaciones.gestor;

import ar.edu.utn.frsf.gestionevaluaciones.dao.CuestionarioDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FinalizarCuestionarioEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.GuardarBloqueCuestionarioEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.LoginCandidatoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.RespuestaPreguntaEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.BloqueCuestionarioDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CandidatoClaveDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CandidatoEvaluadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CuestionarioSalidaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.InstruccionesCuestionarioDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.PreguntaCuestionarioDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.ResultadoCuestionarioDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Candidato;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Competencia;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Cuestionario;
import ar.edu.utn.frsf.gestionevaluaciones.entity.DetalleCuestionario;
import ar.edu.utn.frsf.gestionevaluaciones.entity.ESTADOCUESTIONARIO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Evaluacion;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Factor;
import ar.edu.utn.frsf.gestionevaluaciones.entity.ItemOpcion;
import ar.edu.utn.frsf.gestionevaluaciones.entity.OpcionRespuesta;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Pregunta;
import ar.edu.utn.frsf.gestionevaluaciones.entity.PreguntaCuestionario;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Puesto;
import ar.edu.utn.frsf.gestionevaluaciones.entity.PuestoCompetencia;
import ar.edu.utn.frsf.gestionevaluaciones.entity.RespuestaSeleccionada;
import ar.edu.utn.frsf.gestionevaluaciones.entity.ResultadoCompetencia;
import ar.edu.utn.frsf.gestionevaluaciones.entity.ResultadoFactor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Gestor de la entidad Cuestionario. En CU025 verifica los cuestionarios activos, genera las claves y crea
 * los cuestionarios; en CU026 contiene toda la lógica del cuestionario del candidato: validaciones de acceso,
 * asignación de preguntas, bloques, vigencia, cálculo de resultados y finalización.
 */
@Service
@Transactional(readOnly = true)
public class GestorCuestionarios {

    public static final String MENSAJE_DATOS_INVALIDOS =
            "Los datos ingresados no son válidos o no existe un cuestionario para el Candidato";
    public static final String MENSAJE_TIEMPO_MAXIMO = "Tiempo máximo alcanzado.";
    public static final String MENSAJE_ACCESOS = "Cantidad máxima de accesos alcanzada.";
    public static final String MENSAJE_TIEMPO_ESPERA = "Tiempo de espera alcanzado.";
    public static final String MENSAJE_COMPLETO = "El cuestionario ha sido completado con éxito.";
    public static final String MENSAJE_SIN_RESPONDER = "Debe responder todas las preguntas del bloque.";

    /** Letras y dígitos para las claves (sin 0/O ni 1/I, que se confunden al leerlas). */
    private static final String LETRAS = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String DIGITOS = "23456789";
    private static final int PREGUNTAS_POR_FACTOR = 2;

    private final CuestionarioDAO cuestionarioDAO;
    private final GestorPreguntas gestorPreguntas;
    private final GestorCandidatos gestorCandidatos;
    private final SecureRandom aleatorio = new SecureRandom();

    // Repositorio de configuraciones (application.yml)
    @Value("${app.cuestionario.tiempo-maximo-minutos}")
    private int tiempoMaximoMinutos;
    @Value("${app.cuestionario.cantidad-maxima-accesos}")
    private int cantidadMaximaAccesos;
    @Value("${app.cuestionario.dias-plazo-activo}")
    private int diasPlazoActivo;
    @Value("${app.cuestionario.longitud-clave}")
    private int longitudClave;
    @Value("${app.cuestionario.instrucciones.encabezado}")
    private String instruccionesEncabezado;
    @Value("${app.cuestionario.instrucciones.items}")
    private String instruccionesItems;
    @Value("${app.cuestionario.instrucciones.pie}")
    private String instruccionesPie;

    public GestorCuestionarios(CuestionarioDAO cuestionarioDAO, GestorPreguntas gestorPreguntas,
                               GestorCandidatos gestorCandidatos) {
        this.cuestionarioDAO = cuestionarioDAO;
        this.gestorPreguntas = gestorPreguntas;
        this.gestorCandidatos = gestorCandidatos;
    }

    // =====================================================================
    // CU025 - Evaluar candidatos
    // =====================================================================

    public List<Cuestionario> buscarCuestionariosActivos(List<Integer> nrosCandidatos) {
        return cuestionarioDAO.buscarActivosOEnProcesoPorCandidatos(nrosCandidatos);
    }

    /** CU025 6.A: candidatos que tienen un cuestionario ACTIVO o EN_PROCESO y no pueden evaluarse nuevamente. */
    public List<CandidatoEvaluadoDTO> verificarCuestionariosActivos(List<Integer> nrosCandidatos) {
        return buscarCuestionariosActivos(nrosCandidatos).stream()
                .map(Cuestionario::getCandidato)
                .map(gestorCandidatos::crearCandidatoEvaluadoDTO)
                .toList();
    }

    /** CU025 paso 11: una clave aleatoria (única) para cada candidato a evaluar. */
    public List<CandidatoClaveDTO> generarClaves(List<Integer> nrosCandidatos) {
        List<CandidatoClaveDTO> resultado = new ArrayList<>();
        Set<String> usadas = new HashSet<>();
        for (Integer nroCandidato : nrosCandidatos) {
            Candidato candidato = gestorCandidatos.obtenerCandidato(nroCandidato);
            if (candidato == null || candidato.isEliminado()) {
                throw new IllegalArgumentException("No existe el candidato " + nroCandidato);
            }
            String clave;
            do {
                clave = generarClave();
            } while (!usadas.add(clave));
            resultado.add(gestorCandidatos.crearCandidatoClaveDTO(candidato, clave));
        }
        return resultado;
    }

    /** Clave aleatoria de longitud configurable, con letras y dígitos, que no esté usada por otro cuestionario. */
    public String generarClave() {
        String clave;
        do {
            List<Character> caracteres = new ArrayList<>();
            caracteres.add(LETRAS.charAt(aleatorio.nextInt(LETRAS.length())));
            caracteres.add(DIGITOS.charAt(aleatorio.nextInt(DIGITOS.length())));
            String todos = LETRAS + DIGITOS;
            while (caracteres.size() < longitudClave) {
                caracteres.add(todos.charAt(aleatorio.nextInt(todos.length())));
            }
            Collections.shuffle(caracteres, aleatorio);
            StringBuilder sb = new StringBuilder();
            caracteres.forEach(sb::append);
            clave = sb.toString();
        } while (!claveDisponible(clave));
        return clave;
    }

    /** La clave tiene la longitud configurada, solo letras y dígitos, y ningún cuestionario la usa. */
    public boolean claveDisponible(String clave) {
        return clave != null && clave.length() == longitudClave && clave.matches("[A-Z0-9]+")
                && cuestionarioDAO.buscarPorClave(clave) == null;
    }

    /** Crea el cuestionario en estado ACTIVO, con el tiempo máximo tomado del repositorio de configuraciones. */
    @Transactional
    public Cuestionario generarCuestionario(Evaluacion evaluacion, Candidato candidato, String clave) {
        Cuestionario cuestionario = new Cuestionario(evaluacion, candidato, clave, tiempoMaximoMinutos);
        cuestionarioDAO.guardar(cuestionario);
        return cuestionario;
    }

    public List<Cuestionario> buscarPorEvaluacion(int idEvaluacion) {
        return cuestionarioDAO.buscarPorEvaluacion(idEvaluacion);
    }

    public Cuestionario obtenerPorClave(String clave) {
        return clave == null ? null : cuestionarioDAO.buscarPorClave(clave);
    }

    // =====================================================================
    // CU026 - Completar cuestionario
    // =====================================================================

    /**
     * Ingreso del candidato (CU001 3.A.3) y validaciones de acceso: cantidad de accesos,
     * tiempo máximo (EN_PROCESO) y plazo para comenzar (ACTIVO).
     */
    @Transactional
    public CuestionarioSalidaDTO obtenerCuestionario(LoginCandidatoEntradaDTO datos) {
        Cuestionario cuestionario = obtenerPorClave(datos.getClaveIngreso());

        boolean documentoCoincide = false;
        if (cuestionario != null) {
            Candidato candidato = cuestionario.getCandidato();
            documentoCoincide = candidato.coincideDocumento(datos.getTipoDocumento(), datos.getNroDocumento());
        }
        if (cuestionario == null || !documentoCoincide || !estaActivoOEnProceso(cuestionario)) {
            return CuestionarioSalidaDTO.invalido(MENSAJE_DATOS_INVALIDOS);
        }

        LocalDateTime ahora = LocalDateTime.now();
        DetalleCuestionario detalle = cuestionario.getDetalle();
        detalle.registrarAcceso(ahora);

        boolean superoAccesos = superoMaximoAccesos(cuestionario);
        boolean vencido = estaVencido(cuestionario);
        ESTADOCUESTIONARIO estado = detalle.getEstado();

        if (superoAccesos || (vencido && estado == ESTADOCUESTIONARIO.EN_PROCESO)) {
            terminarSinCompletar(cuestionario, ESTADOCUESTIONARIO.INCOMPLETO, ahora);
            // segundosRestantes = 0 indica que venció el tiempo; > 0, que se superaron los accesos
            int segundos = vencido ? 0 : Math.max(1, segundosRestantes(cuestionario, ahora));
            return crearCuestionarioSalidaDTO(cuestionario, segundos, vencido ? MENSAJE_TIEMPO_MAXIMO : MENSAJE_ACCESOS);
        }
        if (vencido && estado == ESTADOCUESTIONARIO.ACTIVO) {
            terminarSinCompletar(cuestionario, ESTADOCUESTIONARIO.SIN_CONTESTAR, ahora);
            return crearCuestionarioSalidaDTO(cuestionario, 0, MENSAJE_TIEMPO_ESPERA);
        }

        cuestionarioDAO.modificar(cuestionario);
        if (estado == ESTADOCUESTIONARIO.EN_PROCESO && primerBloquePendiente(cuestionario) > cantidadBloques(cuestionario)) {
            // Ya estaban guardados todos los bloques (se cortó antes de finalizar): se completa ahora
            return completar(cuestionario);
        }
        return crearCuestionarioSalidaDTO(cuestionario, segundosRestantes(cuestionario, ahora), null);
    }

    /** Instrucciones del repositorio de configuraciones, para un cuestionario ACTIVO. */
    public InstruccionesCuestionarioDTO obtenerInstrucciones(String claveCuestionario) {
        Cuestionario cuestionario = obtenerCuestionarioVigente(claveCuestionario);
        return crearInstruccionesCuestionarioDTO(cuestionario);
    }

    /**
     * Paso 3 del CU026: asigna al azar 2 preguntas por factor (de los factores con al menos 2 preguntas),
     * las mezcla, las agrupa en bloques y pasa el cuestionario a EN_PROCESO.
     */
    @Transactional
    public CuestionarioSalidaDTO iniciarCuestionario(String claveCuestionario) {
        Cuestionario cuestionario = obtenerCuestionarioVigente(claveCuestionario);
        if (cuestionario.getDetalle().getEstado() != ESTADOCUESTIONARIO.ACTIVO) {
            // ya iniciado (por ejemplo, doble click en Aceptar): no se reasignan preguntas
            return crearCuestionarioSalidaDTO(cuestionario, segundosRestantes(cuestionario, LocalDateTime.now()), null);
        }

        Evaluacion evaluacion = cuestionario.getEvaluacion();
        Puesto puesto = evaluacion.getPuesto();
        int cantPreguntasPorBloque = Math.max(1, evaluacion.getCantPreguntasPorBloque());

        List<Pregunta> elegidas = new ArrayList<>();
        for (PuestoCompetencia puestoCompetencia : puesto.getCompetencias()) {
            Competencia competencia = puestoCompetencia.getCompetencia();
            for (Factor factor : competencia.getFactores()) {
                if (factor.isEliminado()) {
                    continue;
                }
                List<Pregunta> preguntas = gestorPreguntas.buscarPorFactor(factor.getCodigo());
                if (preguntas.size() >= PREGUNTAS_POR_FACTOR) {
                    elegidas.addAll(seleccionarPreguntasAleatorias(preguntas, PREGUNTAS_POR_FACTOR));
                }
            }
        }

        // Se mezclan las preguntas de todos los factores y competencias y se agrupan en bloques
        Collections.shuffle(elegidas, aleatorio);
        for (int i = 0; i < elegidas.size(); i++) {
            int orden = i + 1;
            int nroBloque = i / cantPreguntasPorBloque + 1;
            PreguntaCuestionario preguntaCuestionario = new PreguntaCuestionario(elegidas.get(i), orden, nroBloque);
            cuestionario.agregarPreguntaCuestionario(preguntaCuestionario);
        }

        LocalDateTime ahora = LocalDateTime.now();
        DetalleCuestionario detalle = cuestionario.getDetalle();
        detalle.registrarInicio(ahora);
        detalle.setEstado(ESTADOCUESTIONARIO.EN_PROCESO);
        cuestionarioDAO.modificar(cuestionario);
        return crearCuestionarioSalidaDTO(cuestionario, segundosRestantes(cuestionario, ahora), null);
    }

    /** Primer bloque sin responder, con sus preguntas (las PreguntaCuestionario asignadas al iniciar) y opciones. */
    public BloqueCuestionarioDTO obtenerBloque(String claveCuestionario) {
        Cuestionario cuestionario = obtenerCuestionarioVigente(claveCuestionario);
        if (cuestionario.getDetalle().getEstado() != ESTADOCUESTIONARIO.EN_PROCESO) {
            throw new IllegalStateException("El cuestionario no está en proceso");
        }
        return crearBloqueCuestionarioDTO(cuestionario, primerBloquePendiente(cuestionario));
    }

    /**
     * Botón Siguiente / Finalizar del wizard: valida que se hayan respondido todas las preguntas (6.A),
     * verifica la vigencia, guarda el bloque y, si era el último, calcula los resultados y finaliza.
     */
    @Transactional
    public CuestionarioSalidaDTO responderBloque(GuardarBloqueCuestionarioEntradaDTO datos) {
        Cuestionario cuestionario = obtenerCuestionarioVigente(datos.getClaveCuestionario());

        List<String> sinResponder = validarPreguntasRespondidas(cuestionario, datos);
        if (!sinResponder.isEmpty()) {
            // 6.A: se mantiene el MISMO bloque, no se guarda nada
            return new CuestionarioSalidaDTO(nombreCandidato(cuestionario), nombrePuesto(cuestionario),
                    cuestionario.getDetalle().getEstado(), datos.getNroBloque(), cantidadBloques(cuestionario),
                    cuestionario.getTiempoMaximo(), segundosRestantes(cuestionario, LocalDateTime.now()), true,
                    MENSAJE_SIN_RESPONDER, sinResponder);
        }

        CuestionarioSalidaDTO vigencia = verificarVigencia(datos.getClaveCuestionario());
        if (vigencia.getEstado() == ESTADOCUESTIONARIO.INCOMPLETO) {
            return vigencia;
        }

        guardarBloque(datos);
        if (datos.getNroBloque() >= cantidadBloques(cuestionario)) {
            return completar(cuestionario);
        }
        return crearCuestionarioSalidaDTO(cuestionario, segundosRestantes(cuestionario, LocalDateTime.now()), null);
    }

    /** 6.A: "Pregunta N" (posición en el bloque) de cada pregunta del bloque que no tiene respuesta. */
    public List<String> validarPreguntasRespondidas(Cuestionario cuestionario, GuardarBloqueCuestionarioEntradaDTO datos) {
        Set<String> respondidas = new HashSet<>();
        for (RespuestaPreguntaEntradaDTO respuesta : datos.getRespuestas()) {
            if (respuesta.getOrdenItemSeleccionado() > 0) {
                respondidas.add(respuesta.getCodigoPregunta());
            }
        }
        List<PreguntaCuestionario> preguntas = cuestionario.getPreguntasBloque(datos.getNroBloque());
        List<String> faltantes = new ArrayList<>();
        for (int i = 0; i < preguntas.size(); i++) {
            if (!respondidas.contains(preguntas.get(i).getPregunta().getCodigo())) {
                faltantes.add("Pregunta " + (i + 1));
            }
        }
        return faltantes;
    }

    /** Antes de guardar cada bloque: si venció el tiempo máximo el cuestionario pasa a INCOMPLETO. */
    @Transactional
    public CuestionarioSalidaDTO verificarVigencia(String claveCuestionario) {
        Cuestionario cuestionario = cuestionarioDAO.buscarPorClave(claveCuestionario);
        LocalDateTime ahora = LocalDateTime.now();
        if (estaVencido(cuestionario)) {
            terminarSinCompletar(cuestionario, ESTADOCUESTIONARIO.INCOMPLETO, ahora);
            return crearCuestionarioSalidaDTO(cuestionario, 0, MENSAJE_TIEMPO_MAXIMO);
        }
        return crearCuestionarioSalidaDTO(cuestionario, segundosRestantes(cuestionario, ahora), null);
    }

    /** Registra las respuestas del bloque. Solo se acepta el primer bloque pendiente (no se puede volver atrás). */
    @Transactional
    public void guardarBloque(GuardarBloqueCuestionarioEntradaDTO datos) {
        Cuestionario cuestionario = cuestionarioDAO.buscarPorClave(datos.getClaveCuestionario());
        if (cuestionario.getDetalle().getEstado() != ESTADOCUESTIONARIO.EN_PROCESO
                || datos.getNroBloque() != primerBloquePendiente(cuestionario)) {
            throw new IllegalStateException("El bloque " + datos.getNroBloque() + " no es el bloque pendiente");
        }
        if (datos.getRespuestas().size() != cuestionario.getPreguntasBloque(datos.getNroBloque()).size()) {
            throw new IllegalArgumentException("Deben responderse todas las preguntas del bloque");
        }

        LocalDateTime ahora = LocalDateTime.now();
        for (RespuestaPreguntaEntradaDTO respuesta : datos.getRespuestas()) {
            PreguntaCuestionario preguntaCuestionario = cuestionario.getPreguntaCuestionario(respuesta.getCodigoPregunta());
            if (preguntaCuestionario == null || preguntaCuestionario.getNroBloque() != datos.getNroBloque()) {
                throw new IllegalArgumentException("La pregunta " + respuesta.getCodigoPregunta() + " no es del bloque");
            }
            Pregunta pregunta = preguntaCuestionario.getPregunta();
            OpcionRespuesta opcionRespuesta = pregunta.getOpcionRespuesta();
            ItemOpcion item = opcionRespuesta.getItem(respuesta.getOrdenItemSeleccionado());
            if (item == null) {
                throw new IllegalArgumentException("Opción inválida para la pregunta " + respuesta.getCodigoPregunta());
            }
            preguntaCuestionario.registrarRespuesta(item, ahora);
        }
        cuestionarioDAO.modificar(cuestionario);
    }

    /**
     * Algoritmo (3) del enunciado: total del factor = suma de las ponderaciones seleccionadas / 2;
     * total de la competencia = suma de los totales de sus factores / cantidad de factores evaluados.
     */
    @Transactional
    public void calcularResultados(String claveCuestionario) {
        Cuestionario cuestionario = cuestionarioDAO.buscarPorClave(claveCuestionario);
        if (!cuestionario.getResultadosCompetencia().isEmpty()) {
            return; // ya calculados
        }

        Map<Factor, Double> sumaPorFactor = new LinkedHashMap<>();
        for (PreguntaCuestionario preguntaCuestionario : cuestionario.getPreguntas()) {
            RespuestaSeleccionada respuesta = preguntaCuestionario.getRespuesta();
            Pregunta pregunta = preguntaCuestionario.getPregunta();
            double ponderacion = respuesta == null ? 0.0 : pregunta.getPonderacion(respuesta.getItem());
            Factor factor = pregunta.getFactor();
            sumaPorFactor.merge(factor, ponderacion, Double::sum);
        }

        Map<Competencia, List<Double>> totalesPorCompetencia = new LinkedHashMap<>();
        for (Map.Entry<Factor, Double> entrada : sumaPorFactor.entrySet()) {
            Factor factor = entrada.getKey();
            double total = entrada.getValue() / PREGUNTAS_POR_FACTOR;
            ResultadoFactor resultadoFactor = new ResultadoFactor(factor, total);
            cuestionario.agregarResultadoFactor(resultadoFactor);
            totalesPorCompetencia.computeIfAbsent(factor.getCompetencia(), c -> new ArrayList<>()).add(total);
        }

        for (Map.Entry<Competencia, List<Double>> entrada : totalesPorCompetencia.entrySet()) {
            List<Double> totales = entrada.getValue();
            double total = totales.stream().mapToDouble(Double::doubleValue).sum() / totales.size();
            ResultadoCompetencia resultadoCompetencia = new ResultadoCompetencia(entrada.getKey(), total);
            cuestionario.agregarResultadoCompetencia(resultadoCompetencia);
        }
        cuestionarioDAO.modificar(cuestionario);
    }

    @Transactional
    public ResultadoCuestionarioDTO finalizarCuestionario(FinalizarCuestionarioEntradaDTO datos) {
        Cuestionario cuestionario = cuestionarioDAO.buscarPorClave(datos.getClaveCuestionario());
        LocalDateTime ahora = LocalDateTime.now();
        DetalleCuestionario detalle = cuestionario.getDetalle();
        detalle.registrarFin(ahora);
        detalle.setEstado(ESTADOCUESTIONARIO.COMPLETO);
        cuestionarioDAO.modificar(cuestionario);
        return new ResultadoCuestionarioDTO(ESTADOCUESTIONARIO.COMPLETO, ahora, MENSAJE_COMPLETO);
    }

    // =====================================================================
    // Creación de DTOs a partir de la entidad
    // =====================================================================

    public CuestionarioSalidaDTO crearCuestionarioSalidaDTO(Cuestionario cuestionario, int segundosRestantes,
                                                            String mensaje) {
        ESTADOCUESTIONARIO estado = cuestionario.getDetalle().getEstado();
        boolean terminado = estado != ESTADOCUESTIONARIO.ACTIVO && estado != ESTADOCUESTIONARIO.EN_PROCESO;
        int bloqueActual = terminado ? 0
                : estado == ESTADOCUESTIONARIO.ACTIVO ? 1 : primerBloquePendiente(cuestionario);
        return new CuestionarioSalidaDTO(nombreCandidato(cuestionario), nombrePuesto(cuestionario), estado,
                bloqueActual, cantidadBloques(cuestionario), cuestionario.getTiempoMaximo(), segundosRestantes,
                true, mensaje, null);
    }

    public BloqueCuestionarioDTO crearBloqueCuestionarioDTO(Cuestionario cuestionario, int nroBloque) {
        List<PreguntaCuestionarioDTO> preguntas = cuestionario.getPreguntasBloque(nroBloque).stream()
                .map(PreguntaCuestionario::getPregunta)
                .map(gestorPreguntas::crearPreguntaCuestionarioDTO)
                .toList();
        return new BloqueCuestionarioDTO(nroBloque, cantidadBloques(cuestionario),
                segundosRestantes(cuestionario, LocalDateTime.now()), preguntas);
    }

    public InstruccionesCuestionarioDTO crearInstruccionesCuestionarioDTO(Cuestionario cuestionario) {
        return new InstruccionesCuestionarioDTO(nombreCandidato(cuestionario), nombrePuesto(cuestionario),
                instruccionesEncabezado, Arrays.asList(instruccionesItems.split("\\|")), instruccionesPie,
                cuestionario.getTiempoMaximo());
    }

    /** CU025 (exportación): candidato y clave de un cuestionario ya persistido. */
    public CandidatoClaveDTO crearCandidatoClaveDTO(Cuestionario cuestionario) {
        return gestorCandidatos.crearCandidatoClaveDTO(cuestionario.getCandidato(), cuestionario.getClave());
    }

    // =====================================================================
    // Auxiliares
    // =====================================================================

    /** Calcula los resultados y pasa el cuestionario a COMPLETO (último bloque guardado). */
    private CuestionarioSalidaDTO completar(Cuestionario cuestionario) {
        calcularResultados(cuestionario.getClave());
        ResultadoCuestionarioDTO resultado = finalizarCuestionario(new FinalizarCuestionarioEntradaDTO(cuestionario.getClave()));
        return crearCuestionarioSalidaDTO(cuestionario, 0, resultado.getMensaje());
    }

    /** Cuestionario de la sesión del candidato; debe seguir ACTIVO o EN_PROCESO. */
    private Cuestionario obtenerCuestionarioVigente(String claveCuestionario) {
        Cuestionario cuestionario = obtenerPorClave(claveCuestionario);
        if (cuestionario == null || !estaActivoOEnProceso(cuestionario)) {
            throw new IllegalStateException("El cuestionario ya no está disponible");
        }
        return cuestionario;
    }

    private void terminarSinCompletar(Cuestionario cuestionario, ESTADOCUESTIONARIO estado, LocalDateTime ahora) {
        DetalleCuestionario detalle = cuestionario.getDetalle();
        detalle.setEstado(estado);
        detalle.registrarFin(ahora);
        cuestionarioDAO.modificar(cuestionario);
    }

    /**
     * ACTIVO: superó el plazo para comenzar (días desde la creación de la evaluación).
     * EN_PROCESO: ahora - fechaInicio &gt; tiempoMaximo del cuestionario.
     */
    private boolean estaVencido(Cuestionario cuestionario) {
        DetalleCuestionario detalle = cuestionario.getDetalle();
        LocalDateTime ahora = LocalDateTime.now();
        if (detalle.getEstado() == ESTADOCUESTIONARIO.ACTIVO) {
            LocalDateTime limite = cuestionario.getEvaluacion().getFechaCreacion().atStartOfDay().plusDays(diasPlazoActivo);
            return ahora.isAfter(limite);
        }
        if (detalle.getEstado() == ESTADOCUESTIONARIO.EN_PROCESO && detalle.getFechaInicio() != null) {
            return Duration.between(detalle.getFechaInicio(), ahora).compareTo(
                    Duration.ofMinutes(cuestionario.getTiempoMaximo())) > 0;
        }
        return false;
    }

    /** La cantidad máxima de accesos se controla solo para cuestionarios EN_PROCESO. */
    private boolean superoMaximoAccesos(Cuestionario cuestionario) {
        DetalleCuestionario detalle = cuestionario.getDetalle();
        return detalle.getEstado() == ESTADOCUESTIONARIO.EN_PROCESO
                && detalle.getCantidadAccesos() > cantidadMaximaAccesos;
    }

    private List<Pregunta> seleccionarPreguntasAleatorias(List<Pregunta> preguntas, int cantidad) {
        List<Pregunta> copia = new ArrayList<>(preguntas);
        Collections.shuffle(copia, aleatorio);
        return new ArrayList<>(copia.subList(0, Math.min(cantidad, copia.size())));
    }

    private static boolean estaActivoOEnProceso(Cuestionario cuestionario) {
        ESTADOCUESTIONARIO estado = cuestionario.getDetalle().getEstado();
        return estado == ESTADOCUESTIONARIO.ACTIVO || estado == ESTADOCUESTIONARIO.EN_PROCESO;
    }

    private static int cantidadBloques(Cuestionario cuestionario) {
        return cuestionario.getPreguntas().stream().mapToInt(PreguntaCuestionario::getNroBloque).max().orElse(0);
    }

    /** Primer bloque con alguna pregunta sin responder; cantidadBloques + 1 si ya se respondieron todos. */
    private static int primerBloquePendiente(Cuestionario cuestionario) {
        return cuestionario.getPreguntas().stream()
                .filter(pc -> pc.getRespuesta() == null)
                .mapToInt(PreguntaCuestionario::getNroBloque)
                .min()
                .orElse(cantidadBloques(cuestionario) + 1);
    }

    private static int segundosRestantes(Cuestionario cuestionario, LocalDateTime ahora) {
        long total = cuestionario.getTiempoMaximo() * 60L;
        LocalDateTime inicio = cuestionario.getDetalle().getFechaInicio();
        if (inicio == null) {
            return (int) total;
        }
        long transcurridos = Duration.between(inicio, ahora).getSeconds();
        return (int) Math.max(0, total - transcurridos);
    }

    private static String nombreCandidato(Cuestionario cuestionario) {
        Candidato candidato = cuestionario.getCandidato();
        return candidato.getApellido() + ", " + candidato.getNombre();
    }

    private static String nombrePuesto(Cuestionario cuestionario) {
        return cuestionario.getEvaluacion().getPuesto().getNombre();
    }
}
