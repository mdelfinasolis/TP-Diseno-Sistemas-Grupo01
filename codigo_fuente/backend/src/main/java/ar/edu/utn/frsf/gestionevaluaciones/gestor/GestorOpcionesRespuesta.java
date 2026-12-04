package ar.edu.utn.frsf.gestionevaluaciones.gestor;

import ar.edu.utn.frsf.gestionevaluaciones.dao.OpcionRespuestaDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.ItemOpcionDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.OpcionCuestionarioDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.OpcionRespuestaDetalleDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.OpcionRespuestaListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.ItemOpcion;
import ar.edu.utn.frsf.gestionevaluaciones.entity.OpcionRespuesta;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Gestor de la entidad OpcionRespuesta (y de sus ItemOpcion). */
@Service
@Transactional(readOnly = true)
public class GestorOpcionesRespuesta {

    private final OpcionRespuestaDAO opcionRespuestaDAO;

    public GestorOpcionesRespuesta(OpcionRespuestaDAO opcionRespuestaDAO) {
        this.opcionRespuestaDAO = opcionRespuestaDAO;
    }

    /** CU021: carga de la lista de opciones de respuesta (solo las no eliminadas). */
    public List<OpcionRespuestaListadoDTO> listarOpciones() {
        return opcionRespuestaDAO.buscarTodos().stream()
                .filter(o -> !o.isEliminada())
                .map(this::crearOpcionRespuestaListadoDTO)
                .toList();
    }

    /** CU021: ítems de la opción seleccionada, ordenados por orden, para la grilla de ponderaciones. */
    public OpcionRespuestaDetalleDTO obtenerDetalleOpcion(String nombre) {
        OpcionRespuesta opcion = opcionRespuestaDAO.buscarPorId(nombre);
        if (opcion == null || opcion.isEliminada()) {
            return null;
        }
        return crearOpcionRespuestaDetalleDTO(opcion);
    }

    public OpcionRespuesta obtenerOpcionRespuesta(String nombre) {
        return nombre == null ? null : opcionRespuestaDAO.buscarPorId(nombre);
    }

    // =====================================================================
    // Creación de DTOs a partir de la entidad
    // =====================================================================

    public OpcionRespuestaListadoDTO crearOpcionRespuestaListadoDTO(OpcionRespuesta opcion) {
        return new OpcionRespuestaListadoDTO(opcion.getNombre(), opcion.getDescripcion());
    }

    public OpcionRespuestaDetalleDTO crearOpcionRespuestaDetalleDTO(OpcionRespuesta opcion) {
        List<ItemOpcionDTO> items = opcion.getItems().stream()
                .map(i -> new ItemOpcionDTO(i.getOrden(), i.getDescripcion()))
                .toList();
        return new OpcionRespuestaDetalleDTO(opcion.getNombre(), opcion.getDescripcion(), items);
    }

    /** CU026: opciones que ve el candidato en una pregunta del cuestionario. */
    public List<OpcionCuestionarioDTO> crearOpcionesCuestionarioDTO(OpcionRespuesta opcion) {
        return opcion.getItems().stream()
                .map(this::crearOpcionCuestionarioDTO)
                .toList();
    }

    public OpcionCuestionarioDTO crearOpcionCuestionarioDTO(ItemOpcion item) {
        return new OpcionCuestionarioDTO(item.getOrden(), item.getDescripcion());
    }
}
