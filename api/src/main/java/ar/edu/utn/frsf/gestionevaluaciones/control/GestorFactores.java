package ar.edu.utn.frsf.gestionevaluaciones.control;

import ar.edu.utn.frsf.gestionevaluaciones.dao.FactorDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FactorEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroFactorEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.FactorListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaBuilder;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Competencia;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Factor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static ar.edu.utn.frsf.gestionevaluaciones.control.ValidacionTexto.normalizar;
import static ar.edu.utn.frsf.gestionevaluaciones.control.ValidacionTexto.obligatorio;
import static ar.edu.utn.frsf.gestionevaluaciones.control.ValidacionTexto.vacio;

/** Lógica de negocio de los factores (listados para CU020 y CU021, alta en CU017). */
@Service
@Transactional(readOnly = true)
public class GestorFactores {

    static final int LONGITUD_CODIGO = 20;
    static final int LONGITUD_NOMBRE = 100;
    static final int LONGITUD_DESCRIPCION = 500;

    private final FactorDAO factorDAO;
    private final GestorCompetencias gestorCompetencias;

    public GestorFactores(FactorDAO factorDAO, GestorCompetencias gestorCompetencias) {
        this.factorDAO = factorDAO;
        this.gestorCompetencias = gestorCompetencias;
    }

    /** Factores vigentes de la competencia (ordenados por nro de orden) filtrados por nombre. */
    public List<FactorListadoDTO> buscarFactores(FiltroFactorEntradaDTO filtros) {
        return factorDAO.buscarPorFiltros(filtros.getCodigoCompetencia(), filtros.getNombre()).stream()
                .map(f -> new FactorListadoDTO(f.getCodigo(), f.getNombre(), f.getCompetencia().getNombre(),
                        f.getNroOrden()))
                .toList();
    }

    public Factor obtenerFactor(String codigo) {
        return factorDAO.buscarPorId(codigo);
    }

    /**
     * CU017 (mecanismo para gestionar el orden): números de orden libres en la competencia,
     * es decir los huecos entre los factores existentes y el siguiente al último.
     *
     * @param codigoCompetencia competencia seleccionada
     * @return números de orden disponibles, de menor a mayor
     */
    public List<Integer> listarOrdenesDisponibles(String codigoCompetencia) {
        if (vacio(codigoCompetencia)) {
            return List.of();
        }
        Set<Integer> usados = factorDAO.buscarPorFiltros(codigoCompetencia, "").stream()
                .map(Factor::getNroOrden)
                .collect(Collectors.toSet());
        int maximo = usados.stream().mapToInt(Integer::intValue).max().orElse(0);
        return IntStream.rangeClosed(1, maximo + 1)
                .filter(orden -> !usados.contains(orden))
                .boxed()
                .toList();
    }

    /**
     * CU017: valida (omisiones, código y nombre únicos, nro de orden libre) y registra el factor.
     *
     * @param datos código, nombre, descripción, competencia y nro de orden
     * @return EXITO con "¿Desea cargar otro?", o ERROR con la lista de errores
     */
    @Transactional
    public MensajeSalidaDTO crearFactor(FactorEntradaDTO datos) {
        MensajeSalidaBuilder mensaje = new MensajeSalidaBuilder().agregarErrores(validarDatos(datos));
        String codigo = normalizar(datos.codigo());
        String nombre = normalizar(datos.nombre());
        String codigoCompetencia = normalizar(datos.codigoCompetencia());
        Competencia competencia = codigoCompetencia == null ? null : gestorCompetencias.obtenerCompetencia(codigoCompetencia);
        if (codigoCompetencia != null && (competencia == null || competencia.isEliminada())) {
            mensaje.agregarError("La competencia seleccionada no existe.");
        }
        if (codigo != null && codigo.length() <= LONGITUD_CODIGO) {
            mensaje.agregarErrorSi(!validarCodigoUnico(codigo), "Ya existe un factor con el código " + codigo + ".");
        }
        if (nombre != null && codigoCompetencia != null) {
            mensaje.agregarErrorSi(!validarNombreUnico(nombre, codigoCompetencia),
                    "Ya existe un factor con el nombre " + nombre + " en la competencia.");
        }
        if (datos.nroOrden() != null && codigoCompetencia != null) {
            mensaje.agregarErrorSi(factorDAO.existeNroOrden(codigoCompetencia, datos.nroOrden()),
                    "El nro de orden " + datos.nroOrden() + " ya existe para la competencia seleccionada.");
        }
        if (mensaje.tieneErrores()) {
            return mensaje.build();
        }
        Factor factor = new Factor(codigo, nombre, normalizar(datos.descripcion()), datos.nroOrden(), competencia);
        factorDAO.guardar(factor);
        return mensaje.titulo("Factor creado")
                .descripcion("El factor " + nombre + " se ha creado correctamente. ¿Desea cargar otro?")
                .build();
    }

    /** CU017 2.A: omisiones, longitudes y nro de orden positivo. */
    public List<String> validarDatos(FactorEntradaDTO datos) {
        List<String> errores = new ArrayList<>();
        obligatorio(errores, datos.codigo(), "el código", LONGITUD_CODIGO);
        obligatorio(errores, datos.nombre(), "el nombre", LONGITUD_NOMBRE);
        obligatorio(errores, datos.descripcion(), "la descripción", LONGITUD_DESCRIPCION);
        if (vacio(datos.codigoCompetencia())) {
            errores.add("Debe seleccionar la competencia.");
        }
        if (datos.nroOrden() == null) {
            errores.add("Debe seleccionar el nro de orden.");
        } else if (datos.nroOrden() < 1) {
            errores.add("El nro de orden debe ser mayor que 0.");
        }
        return errores;
    }

    /** @return true si ningún factor tiene ese código */
    public boolean validarCodigoUnico(String codigo) {
        return vacio(codigo) || !factorDAO.existeCodigo(codigo);
    }

    /** @return true si la competencia no tiene otro factor vigente con ese nombre */
    public boolean validarNombreUnico(String nombre, String competencia) {
        return vacio(nombre) || !factorDAO.existeNombre(nombre, competencia);
    }
}
