package ar.edu.utn.frsf.gestionevaluaciones.control;

import ar.edu.utn.frsf.gestionevaluaciones.dao.OpcionRespuestaDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroOpcionRespuestaEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.ItemOpcionEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.OpcionRespuestaEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.ItemOpcionDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaBuilder;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.OpcionRespuestaDetalleDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.OpcionRespuestaListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.OpcionRespuesta;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.IntStream;

import static ar.edu.utn.frsf.gestionevaluaciones.control.ValidacionTexto.normalizar;
import static ar.edu.utn.frsf.gestionevaluaciones.control.ValidacionTexto.obligatorio;
import static ar.edu.utn.frsf.gestionevaluaciones.control.ValidacionTexto.vacio;

/** Lógica de negocio de las opciones de respuesta (CU021, CU022, búsqueda en CU024 y alta en CU029). */
@Service
@Transactional(readOnly = true)
public class GestorOpcionesRespuesta {

    static final int LONGITUD_NOMBRE = 100;
    static final int LONGITUD_DESCRIPCION = 500;
    static final int LONGITUD_ITEM = 100;
    static final int MINIMO_ITEMS = 2;

    private final OpcionRespuestaDAO opcionRespuestaDAO;

    public GestorOpcionesRespuesta(OpcionRespuestaDAO opcionRespuestaDAO) {
        this.opcionRespuestaDAO = opcionRespuestaDAO;
    }

    /** CU024: búsqueda por nombre con criterio "contiene"; sin nombre devuelve todas las vigentes. */
    public List<OpcionRespuestaListadoDTO> buscarOpciones(FiltroOpcionRespuestaEntradaDTO filtros) {
        return opcionRespuestaDAO.buscarPorNombre(filtros == null ? null : filtros.nombre()).stream()
                .map(o -> new OpcionRespuestaListadoDTO(o.getNombre(), o.getDescripcion()))
                .toList();
    }

    /** CU021: carga de la lista de opciones de respuesta (solo las no eliminadas). */
    public List<OpcionRespuestaListadoDTO> listarOpciones() {
        return buscarOpciones(new FiltroOpcionRespuestaEntradaDTO(null));
    }

    /** CU021: ítems de la opción seleccionada, ordenados por orden, para la grilla de ponderaciones. */
    public Optional<OpcionRespuestaDetalleDTO> obtenerDetalleOpcion(String nombre) {
        return opcionRespuestaDAO.buscarOpcional(nombre)
                .filter(o -> !o.isEliminada())
                .map(o -> {
                    List<ItemOpcionDTO> items = o.getItems().stream()
                            .map(i -> new ItemOpcionDTO(i.getOrden(), i.getDescripcion()))
                            .toList();
                    return new OpcionRespuestaDetalleDTO(o.getNombre(), o.getDescripcion(), items);
                });
    }

    public OpcionRespuesta obtenerOpcionRespuesta(String nombre) {
        return nombre == null ? null : opcionRespuestaDAO.buscarPorId(nombre);
    }

    /**
     * CU029: valida (omisiones, nombre único, orden consecutivo, descripciones sin repetir) y registra
     * la opción de respuesta con sus ítems.
     *
     * @param datos nombre, descripción y lista de opciones
     * @return EXITO con "¿Desea cargar otra?", o ERROR con la lista de errores
     */
    @Transactional
    public MensajeSalidaDTO crearOpcion(OpcionRespuestaEntradaDTO datos) {
        MensajeSalidaBuilder mensaje = new MensajeSalidaBuilder().agregarErrores(validarDatos(datos));
        String nombre = normalizar(datos.nombre());
        if (nombre != null && nombre.length() <= LONGITUD_NOMBRE) {
            mensaje.agregarErrorSi(!validarNombreUnico(nombre),
                    "La opción de respuesta " + nombre + " ya existe.");
        }
        List<ItemOpcionEntradaDTO> items = datos.items().stream().filter(Objects::nonNull).toList();
        mensaje.agregarErrorSi(!validarOrdenConsecutivo(items),
                "El orden de visualización debe ser consecutivo (1, 2, 3, ...).");
        mensaje.agregarErrorSi(!validarDescripcionesUnicas(items),
                "La descripción de una opción está más de una vez en la opción de respuesta.");
        if (mensaje.tieneErrores()) {
            return mensaje.build();
        }
        OpcionRespuesta opcion = new OpcionRespuesta(nombre, normalizar(datos.descripcion()));
        items.forEach(item -> opcion.agregarItem(item.orden(), normalizar(item.descripcion())));
        opcionRespuestaDAO.guardar(opcion);
        return mensaje.titulo("Opción de respuesta creada")
                .descripcion("La opción " + nombre + " se ha creado correctamente. ¿Desea cargar otra?")
                .build();
    }

    /** CU029 2.A: omisiones (nombre, descripción, al menos dos opciones completas) y longitudes. */
    public List<String> validarDatos(OpcionRespuestaEntradaDTO datos) {
        List<String> errores = new ArrayList<>();
        obligatorio(errores, datos.nombre(), "el nombre", LONGITUD_NOMBRE);
        obligatorio(errores, datos.descripcion(), "la descripción", LONGITUD_DESCRIPCION);
        List<ItemOpcionEntradaDTO> items = datos.items().stream().filter(Objects::nonNull).toList();
        if (items.size() < MINIMO_ITEMS) {
            errores.add("Debe ingresar al menos " + MINIMO_ITEMS + " opciones.");
        }
        for (ItemOpcionEntradaDTO item : items) {
            String opcion = "la opción " + (item.orden() == null ? "sin orden" : item.orden());
            if (item.orden() == null) {
                errores.add("Todas las opciones deben tener orden de visualización.");
            }
            obligatorio(errores, item.descripcion(), "la descripción de " + opcion, LONGITUD_ITEM);
        }
        return errores;
    }

    /** @return true si no existe una opción de respuesta con ese nombre */
    public boolean validarNombreUnico(String nombre) {
        Predicate<String> existe = n -> opcionRespuestaDAO.buscarPorId(n) != null;
        return vacio(nombre) || !existe.test(nombre.trim().toUpperCase());
    }

    /** CU029 2.C: los órdenes son exactamente 1, 2, ..., n (sin repetir ni saltear). */
    public boolean validarOrdenConsecutivo(List<ItemOpcionEntradaDTO> items) {
        List<Integer> ordenes = items.stream()
                .map(ItemOpcionEntradaDTO::orden)
                .filter(Objects::nonNull)
                .sorted()
                .toList();
        return ordenes.equals(IntStream.rangeClosed(1, ordenes.size()).boxed().toList());
    }

    /** CU029 2.D: ninguna descripción se repite (sin distinguir mayúsculas). */
    public boolean validarDescripcionesUnicas(List<ItemOpcionEntradaDTO> items) {
        Set<String> vistas = new HashSet<>();
        return items.stream()
                .map(ItemOpcionEntradaDTO::descripcion)
                .filter(d -> !vacio(d))
                .allMatch(d -> vistas.add(d.trim().toUpperCase()));
    }
}
