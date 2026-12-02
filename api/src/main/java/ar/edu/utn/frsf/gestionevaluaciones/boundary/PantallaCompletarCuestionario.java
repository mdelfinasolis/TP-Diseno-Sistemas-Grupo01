package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import ar.edu.utn.frsf.gestionevaluaciones.control.GestorCuestionarios;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FinalizarCuestionarioEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.GuardarBloqueCuestionarioEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.LoginCandidatoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.ObtenerBloqueCuestionarioEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.RespuestaPreguntaEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.ResponderBloqueEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.BloqueCuestionarioDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.BloqueVistaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CuestionarioSalidaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.InstruccionesCuestionarioDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.PasoCuestionarioDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.PreguntaCuestionarioDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.ResultadoCuestionarioDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.ESTADOCUESTIONARIO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * CU026 - Completar Cuestionario (actor Candidato). Se llega desde CU001 (3.A.3). Las preguntas se
 * presentan en bloques (wizard) sin posibilidad de volver atrás; el avance se guarda bloque a bloque.
 */
@RestController
@RequestMapping("/api/cuestionario")
@Tag(name = "CU026 - Completar cuestionario")
public class PantallaCompletarCuestionario {

    static final String MENSAJE_TIEMPO_MAXIMO = "Tiempo máximo alcanzado.";
    static final String MENSAJE_ACCESOS = "Cantidad máxima de accesos alcanzada.";
    static final String MENSAJE_TIEMPO_ESPERA = "Tiempo de espera alcanzado.";
    static final String MENSAJE_SIN_CUESTIONARIO = "Debe ingresar con su documento y la clave del cuestionario.";

    private static final String SESION_CLAVE = "cu026.clave";
    private static final String SESION_CUESTIONARIO = "cu026.cuestionario";
    private static final String SESION_BLOQUE = "cu026.bloque";
    private static final String SESION_LIMITE = "cu026.limite";

    private final GestorCuestionarios gestorCuestionarios;

    @Value("${app.cuestionario.instrucciones.encabezado}")
    private String instruccionesEncabezado;
    @Value("${app.cuestionario.instrucciones.items}")
    private String instruccionesItems;
    @Value("${app.cuestionario.instrucciones.pie}")
    private String instruccionesPie;

    public PantallaCompletarCuestionario(GestorCuestionarios gestorCuestionarios) {
        this.gestorCuestionarios = gestorCuestionarios;
    }

    // =====================================================================
    // Ingreso (invocado por CU001 3.A.3) y validaciones de acceso
    // =====================================================================

    /**
     * Registra el acceso al cuestionario del candidato autenticado en CU001 y controla los vencimientos.
     * Devuelve el paso a mostrar: instrucciones (ACTIVO), bloque pendiente (EN_PROCESO) o fin.
     */
    @PostMapping("/ingreso")
    @Operation(summary = "Ingresa al cuestionario del candidato autenticado en CU001")
    public ResponseEntity<?> completarCuestionario(HttpSession session) {
        Object autenticado = session.getAttribute(PantallaAutenticacion.CANDIDATO_AUTENTICADO);
        if (!(autenticado instanceof LoginCandidatoEntradaDTO datos)) {
            return sinCuestionario();
        }
        session.removeAttribute(PantallaAutenticacion.CANDIDATO_AUTENTICADO); // un acceso por autenticación
        limpiarSesion(session);
        CuestionarioSalidaDTO cuestionario = gestorCuestionarios.obtenerCuestionario(datos);
        if (!cuestionario.isValido()) {
            return ManejadorErrores.error(HttpStatus.UNAUTHORIZED, "Autenticación fallida",
                    PantallaAutenticacion.MENSAJE_CANDIDATO_INVALIDO);
        }
        session.setAttribute(SESION_CUESTIONARIO, cuestionario);
        if (cuestionario.getEstado() == ESTADOCUESTIONARIO.INCOMPLETO) {
            String mensaje = cuestionario.getSegundosRestantes() == 0 ? MENSAJE_TIEMPO_MAXIMO : MENSAJE_ACCESOS;
            return ResponseEntity.ok(fin(session, ESTADOCUESTIONARIO.INCOMPLETO, mensaje, true));
        }
        if (cuestionario.getEstado() == ESTADOCUESTIONARIO.SIN_CONTESTAR) {
            return ResponseEntity.ok(fin(session, ESTADOCUESTIONARIO.SIN_CONTESTAR, MENSAJE_TIEMPO_ESPERA, true));
        }
        session.setAttribute(SESION_CLAVE, datos.getClaveIngreso());
        if (cuestionario.getEstado() == ESTADOCUESTIONARIO.EN_PROCESO) {
            // 1.C: se retoma en el primer bloque que aún no fue respondido
            session.setAttribute(SESION_BLOQUE, cuestionario.getBloqueActual());
            session.setAttribute(SESION_LIMITE,
                    System.currentTimeMillis() + cuestionario.getSegundosRestantes() * 1000L);
            return ResponseEntity.ok(paso(PasoCuestionarioDTO.BLOQUE, cuestionario, null, false, null));
        }
        return ResponseEntity.ok(paso(PasoCuestionarioDTO.INSTRUCCIONES, cuestionario, null, false, null));
    }

    // =====================================================================
    // Instrucciones (cuestionario ACTIVO)
    // =====================================================================

    @GetMapping("/instrucciones")
    @Operation(summary = "Instrucciones del cuestionario ACTIVO")
    public ResponseEntity<?> mostrarInstrucciones(HttpSession session) {
        CuestionarioSalidaDTO cuestionario = (CuestionarioSalidaDTO) session.getAttribute(SESION_CUESTIONARIO);
        if (cuestionario == null || session.getAttribute(SESION_CLAVE) == null) {
            return sinCuestionario();
        }
        return ResponseEntity.ok(new InstruccionesCuestionarioDTO(cuestionario.getNombreCandidato(),
                cuestionario.getNombrePuesto(), instruccionesEncabezado,
                Arrays.asList(instruccionesItems.split("\\|")), instruccionesPie,
                formatearTiempo(cuestionario.getTiempoMaximo() * 60L)));
    }

    /** Botón Aceptar de las instrucciones: se asignan las preguntas y comienza el cuestionario. */
    @PostMapping("/aceptar")
    @Operation(summary = "Comienza el cuestionario (asigna las preguntas e inicia el tiempo)")
    public ResponseEntity<?> aceptar(HttpSession session) {
        String clave = (String) session.getAttribute(SESION_CLAVE);
        CuestionarioSalidaDTO cuestionario = (CuestionarioSalidaDTO) session.getAttribute(SESION_CUESTIONARIO);
        if (clave == null || cuestionario == null) {
            return sinCuestionario();
        }
        if (session.getAttribute(SESION_BLOQUE) == null) {
            gestorCuestionarios.iniciarCuestionario(clave);
            session.setAttribute(SESION_BLOQUE, 1);
            session.setAttribute(SESION_LIMITE, System.currentTimeMillis() + cuestionario.getTiempoMaximo() * 60_000L);
        }
        return ResponseEntity.ok(paso(PasoCuestionarioDTO.BLOQUE, cuestionario, null, false, null));
    }

    /** Botón Cancelar (instrucciones) o Salir (wizard): los bloques ya guardados permanecen. */
    @PostMapping("/salir")
    @Operation(summary = "Sale del cuestionario; lo respondido queda guardado")
    public ResponseEntity<Void> salir(HttpSession session) {
        session.invalidate();
        return ResponseEntity.noContent().build();
    }

    // =====================================================================
    // Wizard de bloques
    // =====================================================================

    /** Bloque actual con sus preguntas y opciones (o el fin, si ya se guardaron todos los bloques). */
    @GetMapping("/bloque")
    @Operation(summary = "Bloque actual del cuestionario")
    public ResponseEntity<?> mostrarBloque(HttpSession session) {
        String clave = (String) session.getAttribute(SESION_CLAVE);
        Integer nroBloque = (Integer) session.getAttribute(SESION_BLOQUE);
        if (clave == null || nroBloque == null) {
            return sinCuestionario();
        }
        BloqueCuestionarioDTO bloque = gestorCuestionarios.obtenerBloque(
                new ObtenerBloqueCuestionarioEntradaDTO(clave, nroBloque));
        if (nroBloque > bloque.getCantidadBloques()) {
            return ResponseEntity.ok(terminarCuestionario(session));
        }
        CuestionarioSalidaDTO cuestionario = (CuestionarioSalidaDTO) session.getAttribute(SESION_CUESTIONARIO);
        return ResponseEntity.ok(paso(PasoCuestionarioDTO.BLOQUE, cuestionario, null, false, null,
                cargarBloque(session, bloque)));
    }

    /**
     * Botón Siguiente / Finalizar: valida que se respondan todas las preguntas del bloque (6.A),
     * verifica la vigencia y guarda el bloque. Al guardar el último bloque se calculan los resultados.
     */
    @PostMapping("/bloque")
    @Operation(summary = "Guarda las respuestas del bloque actual y avanza")
    public ResponseEntity<?> responderPreguntas(@RequestBody ResponderBloqueEntradaDTO datos, HttpSession session) {
        String clave = (String) session.getAttribute(SESION_CLAVE);
        Integer nroBloque = (Integer) session.getAttribute(SESION_BLOQUE);
        if (clave == null || nroBloque == null) {
            return sinCuestionario();
        }
        CuestionarioSalidaDTO cuestionario = (CuestionarioSalidaDTO) session.getAttribute(SESION_CUESTIONARIO);
        ObtenerBloqueCuestionarioEntradaDTO datosBloque = new ObtenerBloqueCuestionarioEntradaDTO(clave, nroBloque);
        BloqueCuestionarioDTO bloque = gestorCuestionarios.obtenerBloque(datosBloque);
        if (nroBloque > bloque.getCantidadBloques()) {
            return ResponseEntity.ok(terminarCuestionario(session));
        }
        List<PreguntaCuestionarioDTO> preguntas = gestorCuestionarios.listarPreguntasBloque(datosBloque);
        Map<String, Integer> respuestas = leerRespuestas(datos, preguntas);
        List<String> sinResponder = preguntasSinResponder(preguntas, respuestas);
        if (!sinResponder.isEmpty()) {
            // 6.A: se mantiene el MISMO bloque
            return ResponseEntity.ok(paso(PasoCuestionarioDTO.BLOQUE, cuestionario, null, true, sinResponder,
                    cargarBloque(session, bloque)));
        }
        CuestionarioSalidaDTO vigencia = gestorCuestionarios.verificarVigencia(clave);
        if (vigencia.getEstado() == ESTADOCUESTIONARIO.INCOMPLETO) {
            return ResponseEntity.ok(fin(session, ESTADOCUESTIONARIO.INCOMPLETO, MENSAJE_TIEMPO_MAXIMO, true));
        }
        List<RespuestaPreguntaEntradaDTO> lista = new ArrayList<>();
        respuestas.forEach((codigo, orden) -> lista.add(new RespuestaPreguntaEntradaDTO(codigo, orden)));
        gestorCuestionarios.guardarBloque(new GuardarBloqueCuestionarioEntradaDTO(clave, nroBloque, lista));
        session.setAttribute(SESION_BLOQUE, nroBloque + 1);
        session.setAttribute(SESION_LIMITE, System.currentTimeMillis() + vigencia.getSegundosRestantes() * 1000L);
        if (nroBloque >= bloque.getCantidadBloques()) {
            return ResponseEntity.ok(terminarCuestionario(session));
        }
        return ResponseEntity.ok(paso(PasoCuestionarioDTO.BLOQUE, cuestionario, null, false, null));
    }

    /** 6.A: preguntas sin responder, identificadas por su posición en el bloque ("Pregunta N"). */
    public List<String> preguntasSinResponder(List<PreguntaCuestionarioDTO> preguntas, Map<String, Integer> respuestas) {
        List<String> faltantes = new ArrayList<>();
        for (int i = 0; i < preguntas.size(); i++) {
            if (!respuestas.containsKey(preguntas.get(i).getCodigoPregunta())) {
                faltantes.add("Pregunta " + (i + 1));
            }
        }
        return faltantes;
    }

    // =====================================================================
    // Auxiliares
    // =====================================================================

    /** Último bloque: verifica la vigencia, calcula los resultados y pasa el cuestionario a COMPLETO. */
    private PasoCuestionarioDTO terminarCuestionario(HttpSession session) {
        String clave = (String) session.getAttribute(SESION_CLAVE);
        CuestionarioSalidaDTO vigencia = gestorCuestionarios.verificarVigencia(clave);
        if (vigencia.getEstado() == ESTADOCUESTIONARIO.INCOMPLETO) {
            return fin(session, ESTADOCUESTIONARIO.INCOMPLETO, MENSAJE_TIEMPO_MAXIMO, true);
        }
        gestorCuestionarios.calcularResultados(clave);
        ResultadoCuestionarioDTO resultado =
                gestorCuestionarios.finalizarCuestionario(new FinalizarCuestionarioEntradaDTO(clave));
        return fin(session, resultado.getEstadoFinal(), resultado.getMensaje(), false);
    }

    /** El CU termina: se quitan de la sesión los datos del cuestionario. */
    private PasoCuestionarioDTO fin(HttpSession session, ESTADOCUESTIONARIO estado, String mensaje, boolean alerta) {
        CuestionarioSalidaDTO cuestionario = (CuestionarioSalidaDTO) session.getAttribute(SESION_CUESTIONARIO);
        String nombre = cuestionario != null ? cuestionario.getNombreCandidato() : "";
        limpiarSesion(session);
        return new PasoCuestionarioDTO(PasoCuestionarioDTO.FIN, nombre, estado, mensaje, alerta, List.of(), null);
    }

    private BloqueVistaDTO cargarBloque(HttpSession session, BloqueCuestionarioDTO bloque) {
        String clave = (String) session.getAttribute(SESION_CLAVE);
        List<PreguntaCuestionarioDTO> preguntas = gestorCuestionarios.listarPreguntasBloque(
                new ObtenerBloqueCuestionarioEntradaDTO(clave, bloque.getNroBloque()));
        List<BloqueVistaDTO.PreguntaVistaDTO> vista = preguntas.stream()
                .map(p -> new BloqueVistaDTO.PreguntaVistaDTO(p.getCodigoPregunta(), p.getEnunciado(),
                        gestorCuestionarios.listarOpcionesPregunta(p.getCodigoPregunta())))
                .toList();
        Long limite = (Long) session.getAttribute(SESION_LIMITE);
        long segundosRestantes = limite == null ? 0 : Math.max(0, (limite - System.currentTimeMillis()) / 1000);
        int progreso = bloque.getCantidadBloques() == 0 ? 100
                : (int) Math.round(100.0 * bloque.getNroBloque() / bloque.getCantidadBloques());
        return new BloqueVistaDTO(bloque.getNroBloque(), bloque.getCantidadBloques(),
                bloque.getNroBloque() >= bloque.getCantidadBloques(), progreso, segundosRestantes, vista);
    }

    private static PasoCuestionarioDTO paso(String paso, CuestionarioSalidaDTO cuestionario, String mensaje,
                                            boolean alerta, List<String> sinResponder) {
        return paso(paso, cuestionario, mensaje, alerta, sinResponder, null);
    }

    private static PasoCuestionarioDTO paso(String paso, CuestionarioSalidaDTO cuestionario, String mensaje,
                                            boolean alerta, List<String> sinResponder, BloqueVistaDTO bloque) {
        return new PasoCuestionarioDTO(paso, cuestionario.getNombreCandidato(), cuestionario.getEstado(), mensaje,
                alerta, sinResponder == null ? List.of() : sinResponder, bloque);
    }

    private static Map<String, Integer> leerRespuestas(ResponderBloqueEntradaDTO datos,
                                                       List<PreguntaCuestionarioDTO> preguntas) {
        Map<String, Integer> respuestas = new LinkedHashMap<>();
        for (PreguntaCuestionarioDTO pregunta : preguntas) {
            datos.respuestas().stream()
                    .filter(r -> r != null && pregunta.getCodigoPregunta().equalsIgnoreCase(r.getCodigoPregunta())
                            && r.getOrdenItemSeleccionado() > 0)
                    .findFirst()
                    .ifPresent(r -> respuestas.put(pregunta.getCodigoPregunta(), r.getOrdenItemSeleccionado()));
        }
        return respuestas;
    }

    private static ResponseEntity<MensajeSalidaDTO> sinCuestionario() {
        return ManejadorErrores.error(HttpStatus.UNAUTHORIZED, "Sin cuestionario", MENSAJE_SIN_CUESTIONARIO);
    }

    private static String formatearTiempo(long segundos) {
        return String.format("%02d:%02d:%02d", segundos / 3600, (segundos % 3600) / 60, segundos % 60);
    }

    private void limpiarSesion(HttpSession session) {
        for (String atributo : List.of(SESION_CLAVE, SESION_CUESTIONARIO, SESION_BLOQUE, SESION_LIMITE)) {
            session.removeAttribute(atributo);
        }
    }
}
