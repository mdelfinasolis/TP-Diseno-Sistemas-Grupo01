package ar.edu.utn.frsf.gestionevaluaciones.control;

import ar.edu.utn.frsf.gestionevaluaciones.dao.CompetenciaDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.CompetenciaEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CompetenciaListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaBuilder;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Competencia;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

import static ar.edu.utn.frsf.gestionevaluaciones.control.ValidacionTexto.normalizar;
import static ar.edu.utn.frsf.gestionevaluaciones.control.ValidacionTexto.obligatorio;
import static ar.edu.utn.frsf.gestionevaluaciones.control.ValidacionTexto.vacio;

/** Lógica de negocio de las competencias (listados para CU009, CU017, CU020 y alta en CU013). */
@Service
@Transactional(readOnly = true)
public class GestorCompetencias {

    static final int LONGITUD_CODIGO = 20;
    static final int LONGITUD_NOMBRE = 100;
    static final int LONGITUD_DESCRIPCION = 500;

    private final CompetenciaDAO competenciaDAO;

    public GestorCompetencias(CompetenciaDAO competenciaDAO) {
        this.competenciaDAO = competenciaDAO;
    }

    /** Lista desplegable de competencias (solo las no eliminadas). */
    public List<CompetenciaListadoDTO> listarCompetencias() {
        return competenciaDAO.buscarTodos().stream()
                .filter(c -> !c.isEliminada())
                .map(c -> new CompetenciaListadoDTO(c.getCodigo(), c.getNombre()))
                .toList();
    }

    public Competencia obtenerCompetencia(String codigo) {
        return competenciaDAO.buscarPorId(codigo);
    }

    /**
     * CU013: valida los datos (todas las omisiones juntas, código y nombre únicos) y registra la competencia.
     *
     * @param datos código, nombre y descripción
     * @return EXITO con el mensaje "¿Desea cargar otra?", o ERROR con la lista de errores
     */
    @Transactional
    public MensajeSalidaDTO crearCompetencia(CompetenciaEntradaDTO datos) {
        MensajeSalidaBuilder mensaje = new MensajeSalidaBuilder().agregarErrores(validarDatos(datos));
        String codigo = normalizar(datos.codigo());
        String nombre = normalizar(datos.nombre());
        if (codigo != null && codigo.length() <= LONGITUD_CODIGO) {
            mensaje.agregarErrorSi(!validarCodigoUnico(codigo), "Ya existe una competencia con el código " + codigo + ".");
        }
        if (nombre != null && nombre.length() <= LONGITUD_NOMBRE) {
            mensaje.agregarErrorSi(!validarNombreUnico(nombre), "Ya existe una competencia con el nombre " + nombre + ".");
        }
        if (mensaje.tieneErrores()) {
            return mensaje.build();
        }
        Competencia competencia = new Competencia(codigo, nombre, normalizar(datos.descripcion()));
        competenciaDAO.guardar(competencia);
        return mensaje.titulo("Competencia creada")
                .descripcion("La competencia " + nombre + " se ha creado correctamente. ¿Desea cargar otra?")
                .build();
    }

    /** CU013 2.A: omisiones y campos que superan la longitud máxima. */
    public List<String> validarDatos(CompetenciaEntradaDTO datos) {
        List<String> errores = new ArrayList<>();
        obligatorio(errores, datos.codigo(), "el código", LONGITUD_CODIGO);
        obligatorio(errores, datos.nombre(), "el nombre", LONGITUD_NOMBRE);
        obligatorio(errores, datos.descripcion(), "la descripción", LONGITUD_DESCRIPCION);
        return errores;
    }

    /** @return true si ninguna competencia tiene ese código */
    public boolean validarCodigoUnico(String codigo) {
        return vacio(codigo) || !competenciaDAO.existeCodigo(codigo);
    }

    /** @return true si ninguna competencia tiene ese nombre */
    public boolean validarNombreUnico(String nombre) {
        return vacio(nombre) || !competenciaDAO.existeNombre(nombre);
    }
}
