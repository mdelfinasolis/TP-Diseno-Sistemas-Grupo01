package ar.edu.utn.frsf.gestionevaluaciones.control;

import ar.edu.utn.frsf.gestionevaluaciones.dao.PuestoDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.CompetenciaPuestoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroPuestoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.PuestoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CompetenciaRequeridaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaBuilder;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.PuestoListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Competencia;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Empresa;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Puesto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static ar.edu.utn.frsf.gestionevaluaciones.control.ValidacionTexto.normalizar;
import static ar.edu.utn.frsf.gestionevaluaciones.control.ValidacionTexto.obligatorio;
import static ar.edu.utn.frsf.gestionevaluaciones.control.ValidacionTexto.vacio;

@Service
@Transactional(readOnly = true)
public class GestorPuestos {

    static final int LONGITUD_CODIGO = 20;
    static final int LONGITUD_NOMBRE = 100;
    static final int LONGITUD_DESCRIPCION = 500;
    static final int PONDERACION_MINIMA = 0;
    static final int PONDERACION_MAXIMA = 10;

    private final PuestoDAO puestoDAO;
    private final GestorEmpresas gestorEmpresas;
    private final GestorCompetencias gestorCompetencias;

    public GestorPuestos(PuestoDAO puestoDAO, GestorEmpresas gestorEmpresas, GestorCompetencias gestorCompetencias) {
        this.puestoDAO = puestoDAO;
        this.gestorEmpresas = gestorEmpresas;
        this.gestorCompetencias = gestorCompetencias;
    }

    /**
     * CU009: valida (todas las omisiones, código y nombre únicos, competencias existentes) y registra
     * el puesto con sus competencias requeridas.
     *
     * @param datos código, nombre, descripción, empresa y competencias con su ponderación
     * @return EXITO con "¿Desea cargar otro?", o ERROR con la lista de errores
     */
    @Transactional
    public MensajeSalidaDTO crearPuesto(PuestoEntradaDTO datos) {
        MensajeSalidaBuilder mensaje = new MensajeSalidaBuilder().agregarErrores(validarDatos(datos));
        String codigo = normalizar(datos.codigo());
        String nombre = normalizar(datos.nombre());
        if (codigo != null && codigo.length() <= LONGITUD_CODIGO) {
            mensaje.agregarErrorSi(!validarCodigoUnico(codigo), "Ya existe un puesto con el código " + codigo + ".");
        }
        if (nombre != null && nombre.length() <= LONGITUD_NOMBRE) {
            mensaje.agregarErrorSi(!validarNombreUnico(nombre), "Ya existe un puesto con el nombre " + nombre + ".");
        }
        Empresa empresa = datos.idEmpresa() == null ? null : gestorEmpresas.obtenerEmpresa(datos.idEmpresa());
        mensaje.agregarErrorSi(datos.idEmpresa() != null && empresa == null, "La empresa seleccionada no existe.");
        Map<String, Competencia> competencias = new LinkedHashMap<>();
        for (CompetenciaPuestoEntradaDTO requerida : datos.competencias()) {
            String codigoCompetencia = normalizar(requerida.codigoCompetencia());
            if (codigoCompetencia == null || competencias.containsKey(codigoCompetencia)) {
                continue; // lo informa validarDatos
            }
            Competencia competencia = gestorCompetencias.obtenerCompetencia(codigoCompetencia);
            if (competencia == null || competencia.isEliminada()) {
                mensaje.agregarError("La competencia " + codigoCompetencia + " no existe.");
            } else {
                competencias.put(codigoCompetencia, competencia);
            }
        }
        if (mensaje.tieneErrores()) {
            return mensaje.build();
        }
        Puesto puesto = new Puesto(codigo, nombre, normalizar(datos.descripcion()), empresa);
        for (CompetenciaPuestoEntradaDTO requerida : datos.competencias()) {
            puesto.agregarCompetencia(competencias.get(normalizar(requerida.codigoCompetencia())),
                    requerida.ponderacionMinima());
        }
        puestoDAO.guardar(puesto);
        return mensaje.titulo("Puesto creado")
                .descripcion("El puesto " + nombre + " se ha creado correctamente. ¿Desea cargar otro?")
                .build();
    }

    /**
     * CU009 2.A: omisiones, longitudes, al menos una competencia, ponderaciones entre 0 y 10
     * y cada competencia una sola vez.
     */
    public List<String> validarDatos(PuestoEntradaDTO datos) {
        List<String> errores = new ArrayList<>();
        obligatorio(errores, datos.codigo(), "el código", LONGITUD_CODIGO);
        obligatorio(errores, datos.nombre(), "el nombre del puesto", LONGITUD_NOMBRE);
        obligatorio(errores, datos.descripcion(), "la descripción", LONGITUD_DESCRIPCION);
        if (datos.idEmpresa() == null) {
            errores.add("Falta seleccionar la empresa.");
        }
        if (datos.competencias().isEmpty()) {
            errores.add("Falta agregar al menos una competencia con su ponderación.");
        }
        Set<String> vistas = new HashSet<>();
        for (CompetenciaPuestoEntradaDTO requerida : datos.competencias()) {
            String codigo = normalizar(requerida.codigoCompetencia());
            if (codigo == null) {
                errores.add("Falta seleccionar la competencia en una de las características del puesto.");
            } else if (!vistas.add(codigo)) {
                errores.add("La competencia " + codigo + " está más de una vez: cada competencia puede existir"
                        + " una sola vez para el puesto.");
            }
            Integer ponderacion = requerida.ponderacionMinima();
            if (ponderacion == null) {
                errores.add("Falta ingresar la ponderación de la competencia " + (codigo == null ? "" : codigo) + ".");
            } else if (ponderacion < PONDERACION_MINIMA || ponderacion > PONDERACION_MAXIMA) {
                errores.add("La ponderación de la competencia " + (codigo == null ? "" : codigo)
                        + " debe estar entre " + PONDERACION_MINIMA + " y " + PONDERACION_MAXIMA + ".");
            }
        }
        return errores;
    }

    /** @return true si ningún puesto tiene ese código */
    public boolean validarCodigoUnico(String codigo) {
        return vacio(codigo) || !puestoDAO.existeCodigo(codigo);
    }

    /** @return true si ningún puesto tiene ese nombre */
    public boolean validarNombreUnico(String nombre) {
        return vacio(nombre) || !puestoDAO.existeNombre(nombre);
    }

    /** CU028: carga de la lista desplegable de nombres de puesto (solo no eliminados). */
    public List<PuestoListadoDTO> listarPuestos() {
        return puestoDAO.buscarTodos().stream()
                .filter(p -> !p.isEliminado())
                .map(this::aListadoDTO)
                .toList();
    }

    public List<PuestoListadoDTO> buscarPuestos(FiltroPuestoEntradaDTO filtros) {
        return puestoDAO.buscarPorFiltros(filtros.getCodigo(), filtros.getNombre(), filtros.getEmpresa()).stream()
                .map(this::aListadoDTO)
                .toList();
    }

    public Puesto obtenerPuesto(String codigo) {
        return puestoDAO.buscarPorId(codigo);
    }

    /** CU025: competencias requeridas por el puesto con su ponderación mínima (evaluable se calcula después). */
    public List<CompetenciaRequeridaDTO> listarCompetenciasRequeridas(String codigoPuesto) {
        Puesto puesto = puestoDAO.buscarPorId(codigoPuesto);
        if (puesto == null) {
            return List.of();
        }
        return puesto.getCompetencias().stream()
                .map(pc -> new CompetenciaRequeridaDTO(pc.getCompetencia().getCodigo(), pc.getCompetencia().getNombre(),
                        pc.getPonderacionMinima(), false))
                .sorted(Comparator.comparing(CompetenciaRequeridaDTO::getCompetencia))
                .toList();
    }

    private PuestoListadoDTO aListadoDTO(Puesto p) {
        return new PuestoListadoDTO(p.getCodigo(), p.getNombre(), p.getEmpresa().getNombre());
    }
}
