package ar.edu.utn.frsf.gestionevaluaciones.control;

import ar.edu.utn.frsf.gestionevaluaciones.control.importacion.ActualizarCandidatoEstrategia;
import ar.edu.utn.frsf.gestionevaluaciones.control.importacion.CrearCandidatoEstrategia;
import ar.edu.utn.frsf.gestionevaluaciones.control.importacion.EliminarCandidatoEstrategia;
import ar.edu.utn.frsf.gestionevaluaciones.control.importacion.EstrategiaImportacion;
import ar.edu.utn.frsf.gestionevaluaciones.control.importacion.LectorCandidatosCSV;
import ar.edu.utn.frsf.gestionevaluaciones.control.importacion.LecturaCandidatos;
import ar.edu.utn.frsf.gestionevaluaciones.dao.CandidatoDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.CandidatoImportadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroCandidatoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.ImportarCandidatosEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CandidatoEvaluadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.ResultadoImportacionDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Candidato;
import ar.edu.utn.frsf.gestionevaluaciones.entity.TIPODOCUMENTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.TIPOIMPORTACION;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class GestorCandidatos {

    private final CandidatoDAO candidatoDAO;
    private final LectorCandidatosCSV lectorCandidatos;
    private final EstrategiaImportacion crearCandidato = new CrearCandidatoEstrategia();
    private final EstrategiaImportacion actualizarCandidato = new ActualizarCandidatoEstrategia();
    private final EstrategiaImportacion eliminarCandidato = new EliminarCandidatoEstrategia();

    public GestorCandidatos(CandidatoDAO candidatoDAO, LectorCandidatosCSV lectorCandidatos) {
        this.candidatoDAO = candidatoDAO;
        this.lectorCandidatos = lectorCandidatos;
    }

    /**
     * CU006: importa los candidatos del archivo .csv. El nro de candidato es la clave única de cada fila:
     * si no existe se crea, si existe se actualiza y si la fila indica Eliminado = True se da de baja.
     * Las filas inválidas (o con un documento que ya tiene otro candidato) se informan y no se importan.
     *
     * @param datos nombre y contenido del archivo
     * @return cantidad de candidatos creados, actualizados y eliminados, y las líneas con error
     * @throws ArchivoInvalidoException si el archivo está vacío o no tiene las columnas esperadas
     */
    @Transactional
    public ResultadoImportacionDTO importarCandidatos(ImportarCandidatosEntradaDTO datos) {
        LecturaCandidatos lectura = lectorCandidatos.leer(new ByteArrayInputStream(datos.contenido()));
        Map<TIPOIMPORTACION, Integer> cantidades = new EnumMap<>(TIPOIMPORTACION.class);
        List<String> errores = new ArrayList<>(lectura.errores());
        for (CandidatoImportadoDTO registro : lectura.registros()) {
            Candidato otro = candidatoDAO.buscarPorTipoYNroDocumento(registro.tipoDocumento(), registro.nroDocumento());
            if (otro != null && otro.getNroCandidato() != registro.nroCandidato()) {
                errores.add("Línea " + registro.nroLinea() + ": el documento " + registro.tipoDocumento() + " "
                        + registro.nroDocumento() + " ya corresponde al candidato " + otro.getNroCandidato() + ".");
                continue;
            }
            Candidato existente = candidatoDAO.buscarPorId(registro.nroCandidato());
            TIPOIMPORTACION resultado = seleccionarEstrategia(registro, existente)
                    .aplicar(registro, existente, candidatoDAO);
            contabilizar(cantidades, resultado);
        }
        errores.sort(Comparator.comparingInt(GestorCandidatos::numeroDeLinea));
        return new ResultadoImportacionDTO(cantidades.getOrDefault(TIPOIMPORTACION.CREADO, 0),
                cantidades.getOrDefault(TIPOIMPORTACION.ACTUALIZADO, 0),
                cantidades.getOrDefault(TIPOIMPORTACION.ELIMINADO, 0), errores);
    }

    /** Strategy: elige qué hacer con la fila. */
    private EstrategiaImportacion seleccionarEstrategia(CandidatoImportadoDTO registro, Candidato existente) {
        if (registro.eliminado()) {
            return eliminarCandidato;
        }
        return existente == null ? crearCandidato : actualizarCandidato;
    }

    private static void contabilizar(Map<TIPOIMPORTACION, Integer> cantidades, TIPOIMPORTACION tipo) {
        cantidades.merge(tipo, 1, Integer::sum);
    }

    private static int numeroDeLinea(String error) {
        String numero = error.replaceAll("^Línea (\\d+):.*$", "$1");
        return numero.matches("\\d+") ? Integer.parseInt(numero) : Integer.MAX_VALUE;
    }

    /** CU025: búsqueda de candidatos (sin filtros devuelve todos los no eliminados). */
    public List<CandidatoEvaluadoDTO> buscarCandidatos(FiltroCandidatoEntradaDTO filtros) {
        return candidatoDAO.buscarPorFiltros(filtros.getApellido(), filtros.getNombre(), filtros.getNroCandidato())
                .stream()
                .map(c -> new CandidatoEvaluadoDTO(c.getApellido(), c.getNombre(), c.getTipoDocumento(),
                        c.getNroDocumento(), c.getNroCandidato(), null))
                .toList();
    }

    public Candidato obtenerCandidato(int nroCandidato) {
        return candidatoDAO.buscarPorId(nroCandidato);
    }

    /** CU001 3.A.2: candidato (no eliminado) con ese tipo y número de documento, o null. */
    public Candidato obtenerPorDocumento(TIPODOCUMENTO tipo, String nroDocumento) {
        if (tipo == null || nroDocumento == null || nroDocumento.isBlank()) {
            return null;
        }
        Candidato candidato = candidatoDAO.buscarPorTipoYNroDocumento(tipo, nroDocumento.trim().toUpperCase());
        return candidato == null || candidato.isEliminado() ? null : candidato;
    }
}
