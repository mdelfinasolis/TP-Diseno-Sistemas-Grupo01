package ar.edu.utn.frsf.gestionevaluaciones.control;

import ar.edu.utn.frsf.gestionevaluaciones.dao.PreguntaDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroPreguntaEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.PonderacionItemEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.PreguntaEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.ItemPonderacionDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaBuilder;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.PreguntaDetalleDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.PreguntaListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.ACCIONAUDITORIA;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Factor;
import ar.edu.utn.frsf.gestionevaluaciones.entity.ItemOpcion;
import ar.edu.utn.frsf.gestionevaluaciones.entity.OpcionRespuesta;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Pregunta;
import ar.edu.utn.frsf.gestionevaluaciones.entity.PreguntaItemPonderacion;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static ar.edu.utn.frsf.gestionevaluaciones.control.ValidacionTexto.vacio;

@Service
@Transactional(readOnly = true)
public class GestorPreguntas {

    static final int LONGITUD_NOMBRE = 100;
    static final int LONGITUD_ENUNCIADO = 500;
    static final int LONGITUD_DESCRIPCION = 500;
    static final double SUMA_PONDERACIONES = 10.0;

    static final String MENSAJE_PREGUNTA_REPETIDA = "La pregunta ya existe para esa competencia y factor: hay una"
            + " pregunta con el mismo nombre o con el mismo texto de pregunta.";

    private final PreguntaDAO preguntaDAO;
    private final GestorFactores gestorFactores;
    private final GestorOpcionesRespuesta gestorOpcionesRespuesta;
    private final GestorAuditoria gestorAuditoria;

    public GestorPreguntas(PreguntaDAO preguntaDAO, GestorFactores gestorFactores,
                           GestorOpcionesRespuesta gestorOpcionesRespuesta, GestorAuditoria gestorAuditoria) {
        this.preguntaDAO = preguntaDAO;
        this.gestorFactores = gestorFactores;
        this.gestorOpcionesRespuesta = gestorOpcionesRespuesta;
        this.gestorAuditoria = gestorAuditoria;
    }

    /**
     * CU020: búsqueda de preguntas. Sin filtros devuelve todas las no eliminadas.
     * La columna "Pregunta" de la grilla muestra el texto de la pregunta (enunciado).
     */
    public List<PreguntaListadoDTO> buscarPreguntas(FiltroPreguntaEntradaDTO filtros) {
        List<Pregunta> preguntas = preguntaDAO.buscarPorFiltros(
                filtros.getCodigoCompetencia(), filtros.getCodigoFactor(), filtros.getNombre());
        return preguntas.stream()
                .map(p -> new PreguntaListadoDTO(
                        p.getCodigo(),
                        p.getFactor().getCompetencia().getNombre(),
                        p.getFactor().getNombre(),
                        p.getEnunciado()))
                .toList();
    }

    /** CU021: valida, verifica que no exista en el factor y registra la nueva pregunta con sus ponderaciones. */
    @Transactional
    public MensajeSalidaDTO crearPregunta(PreguntaEntradaDTO datos) {
        // Se acumulan TODOS los errores (omisiones y longitudes, ponderaciones)
        MensajeSalidaBuilder mensaje = new MensajeSalidaBuilder()
                .agregarErrores(validarDatos(datos))
                .agregarErrores(validarPonderaciones(datos.getPonderaciones()));
        if (mensaje.tieneErrores()) {
            return mensaje.build();
        }
        if (preguntaDAO.existeEnFactor(datos.getCodigoFactor(), datos.getNombre(), datos.getEnunciado())) {
            return mensaje.titulo("La pregunta ya existe en el factor").agregarError(MENSAJE_PREGUNTA_REPETIDA)
                    .campoConFoco("nombre").build();
        }
        Factor factor = gestorFactores.obtenerFactor(datos.getCodigoFactor());
        OpcionRespuesta opcionRespuesta = gestorOpcionesRespuesta.obtenerOpcionRespuesta(datos.getNombreOpcionRespuesta());
        if (factor == null || factor.isEliminado() || opcionRespuesta == null || opcionRespuesta.isEliminada()) {
            return mensaje.agregarError("El factor o la opción de respuesta seleccionados no existen.").build();
        }
        mensaje.agregarErrores(validarItems(opcionRespuesta, datos.getPonderaciones()));
        if (mensaje.tieneErrores()) {
            return mensaje.build();
        }
        Pregunta pregunta = new Pregunta(datos.getNombre(), datos.getEnunciado(), datos.getDescripcion(),
                factor, opcionRespuesta);
        cargarPonderaciones(pregunta, opcionRespuesta, datos.getPonderaciones());
        preguntaDAO.guardar(pregunta);
        return mensaje.titulo("Pregunta creada")
                .descripcion("La Pregunta " + datos.getNombre() + " se ha creado correctamente. ¿Desea cargar otra?")
                .build();
    }

    /**
     * CU022: datos de la pregunta a modificar, con la ponderación de cada ítem de su opción de respuesta.
     *
     * @param codigo código de la pregunta
     * @return el detalle, o vacío si la pregunta no existe o está eliminada
     */
    public Optional<PreguntaDetalleDTO> obtenerDetallePregunta(String codigo) {
        return Optional.ofNullable(preguntaDAO.buscarPorId(codigo))
                .filter(p -> !p.isEliminada())
                .map(p -> {
                    Factor factor = p.getFactor();
                    List<ItemPonderacionDTO> items = p.getOpcionRespuesta().getItems().stream()
                            .map(i -> new ItemPonderacionDTO(i.getOrden(), i.getDescripcion(), p.getPonderacion(i)))
                            .toList();
                    return new PreguntaDetalleDTO(p.getCodigo(), p.getNombre(), p.getEnunciado(), p.getDescripcion(),
                            factor.getCompetencia().getCodigo(), factor.getCompetencia().getNombre(),
                            factor.getCodigo(), factor.getNombre(), p.getOpcionRespuesta().getNombre(), items);
                });
    }

    /**
     * CU022: valida igual que el alta (la competencia y el factor no cambian), verifica que no exista otra
     * pregunta igual en el factor, actualiza la pregunta y registra la auditoría.
     *
     * @param datos   datos editados (el código identifica la pregunta)
     * @param usuario consultor que realiza la modificación
     * @return EXITO ("La operación ha culminado con éxito") o ERROR con los errores
     */
    @Transactional
    public MensajeSalidaDTO modificarPregunta(PreguntaEntradaDTO datos, String usuario) {
        Pregunta pregunta = vacio(datos.getCodigo()) ? null : preguntaDAO.buscarPorId(datos.getCodigo());
        if (pregunta == null || pregunta.isEliminada()) {
            return new MensajeSalidaBuilder().agregarError("La pregunta no existe en el sistema.").build();
        }
        datos.setCodigoFactor(pregunta.getFactor().getCodigo()); // la competencia y el factor son de solo lectura
        MensajeSalidaBuilder mensaje = new MensajeSalidaBuilder()
                .agregarErrores(validarDatos(datos))
                .agregarErrores(validarPonderaciones(datos.getPonderaciones()));
        if (mensaje.tieneErrores()) {
            return mensaje.build();
        }
        if (preguntaDAO.existeEnFactorExcluyendo(datos.getCodigoFactor(), datos.getNombre(), datos.getEnunciado(),
                pregunta.getCodigo())) {
            return mensaje.titulo("La pregunta ya existe en el factor").agregarError(MENSAJE_PREGUNTA_REPETIDA)
                    .campoConFoco("nombre").build();
        }
        OpcionRespuesta opcionRespuesta = gestorOpcionesRespuesta.obtenerOpcionRespuesta(datos.getNombreOpcionRespuesta());
        if (opcionRespuesta == null || opcionRespuesta.isEliminada()) {
            return mensaje.agregarError("La opción de respuesta seleccionada no existe.").build();
        }
        mensaje.agregarErrores(validarItems(opcionRespuesta, datos.getPonderaciones()));
        if (mensaje.tieneErrores()) {
            return mensaje.build();
        }
        pregunta.actualizarDatos(datos.getNombre(), datos.getEnunciado(), datos.getDescripcion(), opcionRespuesta);
        pregunta.limpiarPonderaciones();
        cargarPonderaciones(pregunta, opcionRespuesta, datos.getPonderaciones());
        preguntaDAO.modificar(pregunta);
        gestorAuditoria.registrar(usuario, ACCIONAUDITORIA.MODIFICACION, pregunta);
        return mensaje.titulo("Pregunta modificada").descripcion("La operación ha culminado con éxito").build();
    }

    /**
     * CU023: baja lógica de la pregunta y registro de auditoría con el usuario y la fecha y hora.
     *
     * @param codigo  código de la pregunta
     * @param usuario consultor que la elimina
     * @return EXITO ("Los datos de la pregunta X han sido eliminados del sistema.") o ERROR si no existe
     */
    @Transactional
    public MensajeSalidaDTO darDeBajaPregunta(String codigo, String usuario) {
        Pregunta pregunta = vacio(codigo) ? null : preguntaDAO.buscarPorId(codigo);
        if (pregunta == null || pregunta.isEliminada()) {
            return new MensajeSalidaBuilder().agregarError("La pregunta no existe en el sistema.").build();
        }
        preguntaDAO.eliminarLogico(codigo);
        gestorAuditoria.registrar(usuario, ACCIONAUDITORIA.BAJA, pregunta);
        return new MensajeSalidaBuilder().titulo("Pregunta eliminada")
                .descripcion("Los datos de la pregunta " + pregunta.getNombre() + " han sido eliminados del sistema.")
                .build();
    }

    /** Los ítems ponderados deben pertenecer a la opción de respuesta elegida. */
    private static List<String> validarItems(OpcionRespuesta opcionRespuesta, List<PonderacionItemEntradaDTO> ponderaciones) {
        return ponderaciones.stream()
                .filter(p -> opcionRespuesta.getItem(p.getOrdenItem()) == null)
                .map(p -> "El ítem " + p.getOrdenItem() + " no pertenece a la opción de respuesta.")
                .toList();
    }

    /** Crea una ponderación por ítem (los ítems ya fueron validados). */
    private static void cargarPonderaciones(Pregunta pregunta, OpcionRespuesta opcionRespuesta,
                                            List<PonderacionItemEntradaDTO> ponderaciones) {
        for (PonderacionItemEntradaDTO ponderacion : ponderaciones) {
            ItemOpcion item = opcionRespuesta.getItem(ponderacion.getOrdenItem());
            pregunta.agregarPonderacion(new PreguntaItemPonderacion(pregunta, item, ponderacion.getPonderacion()));
        }
    }

    /** Obligatorios omitidos y campos que superan su longitud máxima. */
    public List<String> validarDatos(PreguntaEntradaDTO datos) {
        List<String> errores = new ArrayList<>();
        if (vacio(datos.getCodigoFactor())) {
            errores.add("Debe seleccionar la competencia y el factor.");
        }
        if (vacio(datos.getNombre())) {
            errores.add("El nombre de la pregunta es obligatorio.");
        } else if (datos.getNombre().length() > LONGITUD_NOMBRE) {
            errores.add("El nombre de la pregunta supera los " + LONGITUD_NOMBRE + " caracteres.");
        }
        if (vacio(datos.getEnunciado())) {
            errores.add("La pregunta es obligatoria.");
        } else if (datos.getEnunciado().length() > LONGITUD_ENUNCIADO) {
            errores.add("La pregunta supera los " + LONGITUD_ENUNCIADO + " caracteres.");
        }
        if (!vacio(datos.getDescripcion()) && datos.getDescripcion().length() > LONGITUD_DESCRIPCION) {
            errores.add("La descripción supera los " + LONGITUD_DESCRIPCION + " caracteres.");
        }
        if (vacio(datos.getNombreOpcionRespuesta())) {
            errores.add("Debe seleccionar la opción de respuesta.");
        }
        return errores;
    }

    /** Las ponderaciones son siempre 0 o positivas y deben sumar exactamente 10 puntos. */
    public List<String> validarPonderaciones(List<PonderacionItemEntradaDTO> ponderaciones) {
        List<String> errores = new ArrayList<>();
        if (ponderaciones == null || ponderaciones.isEmpty()) {
            return errores; // sin opción de respuesta seleccionada: lo informa validarDatos
        }
        if (ponderaciones.stream().anyMatch(p -> p.getPonderacion() < 0)) {
            errores.add("Las ponderaciones deben ser 0 o positivas.");
        }
        double suma = ponderaciones.stream().mapToDouble(PonderacionItemEntradaDTO::getPonderacion).sum();
        if (Math.abs(suma - SUMA_PONDERACIONES) > 1e-9) {
            errores.add("Las ponderaciones deben sumar 10 puntos (suman " + formatear(suma) + ").");
        }
        return errores;
    }

    /** CU025: cantidad de preguntas vigentes de cada factor. */
    public Map<String, Integer> contarPreguntasPorFactor(List<String> codigosFactor) {
        return preguntaDAO.contarPorFactores(codigosFactor);
    }

    /** CU026: preguntas vigentes del factor, para la selección aleatoria. */
    public List<Pregunta> buscarPorFactor(String codigoFactor) {
        return preguntaDAO.buscarPorFactor(codigoFactor);
    }

    public Pregunta obtenerPregunta(String codigo) {
        return preguntaDAO.buscarPorId(codigo);
    }

    private static String formatear(double valor) {
        return valor == Math.rint(valor) ? String.valueOf((long) valor) : String.valueOf(valor);
    }
}
