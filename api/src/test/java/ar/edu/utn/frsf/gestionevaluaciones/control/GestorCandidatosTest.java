package ar.edu.utn.frsf.gestionevaluaciones.control;

import ar.edu.utn.frsf.gestionevaluaciones.control.importacion.ArchivoInvalidoException;
import ar.edu.utn.frsf.gestionevaluaciones.control.importacion.LectorCandidatosCSV;
import ar.edu.utn.frsf.gestionevaluaciones.dao.CandidatoDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroCandidatoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.ImportarCandidatosEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.ResultadoImportacionDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Candidato;
import ar.edu.utn.frsf.gestionevaluaciones.entity.GENERO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.TIPODOCUMENTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Pruebas unitarias de GestorCandidatos: CU006 (lector CSV real y estrategias) y búsquedas de CU001/CU025. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GestorCandidatosTest {

    private static final String ENCABEZADO = "Nro candidato;Apellido;Nombre;Nro documento;Tipo documento;"
            + "Fecha de nacimiento (aaaa-mm-dd);Género (H/M);Nacionalidad;Email;Escolaridad;Eliminado (True/False)\n";

    @Mock
    private CandidatoDAO candidatoDAO;
    private GestorCandidatos gestor;

    @BeforeEach
    void crearGestor() {
        gestor = new GestorCandidatos(candidatoDAO, new LectorCandidatosCSV());
    }

    private ResultadoImportacionDTO importar(String filas) {
        byte[] contenido = ("\uFEFF" + ENCABEZADO + filas).getBytes(StandardCharsets.UTF_8);
        return gestor.importarCandidatos(new ImportarCandidatosEntradaDTO("c.csv", contenido));
    }

    private static Candidato candidato(int nro, String doc) {
        return new Candidato(nro, "ANA", "GARCÍA", TIPODOCUMENTO.DNI, doc, LocalDate.of(1990, 1, 1), GENERO.M, "AR", null, null);
    }

    @Test
    void creaActualizaYEliminaSegunCadaFila() {
        Candidato existente = candidato(16, "42000016");
        Candidato aEliminar = candidato(17, "42000017");
        when(candidatoDAO.buscarPorId(16)).thenReturn(existente);
        when(candidatoDAO.buscarPorId(17)).thenReturn(aEliminar);

        ResultadoImportacionDTO r = importar("""
                101;"Paz";Martina;43000101;dni;2000-05-14;m;Argentina;mpaz@mail.com;Universitario;False
                16;García;Ana María;42000016;DNI;1993-05-11;M;Argentina;;Posgrado;false

                17;Molina;Pablo;42000017;DNI;;;;;;TRUE
                18;Nuevo;Eliminado;42000018;LE;1980-01-01;H;;;;True
                """);

        assertThat(r.candidatosCreados()).isEqualTo(1);
        assertThat(r.candidatosActualizados()).isEqualTo(1);
        assertThat(r.candidatosEliminados()).isEqualTo(2);
        assertThat(r.errores()).isEmpty();
        ArgumentCaptor<Candidato> guardados = ArgumentCaptor.forClass(Candidato.class);
        verify(candidatoDAO, org.mockito.Mockito.times(2)).guardar(guardados.capture());
        assertThat(guardados.getAllValues()).extracting(Candidato::getNroCandidato).containsExactly(101, 18);
        assertThat(guardados.getAllValues().get(0).getApellido()).isEqualTo("PAZ");
        assertThat(existente.getNombre()).isEqualTo("ANA MARÍA");
        assertThat(existente.getEscolaridad()).isEqualTo("POSGRADO");
        verify(candidatoDAO).modificar(existente);
        verify(candidatoDAO).eliminarLogico(17);
        verify(candidatoDAO).eliminarLogico(18);
    }

    @Test
    void informaLasLineasInvalidasOrdenadasYNoLasImporta() {
        when(candidatoDAO.buscarPorTipoYNroDocumento(TIPODOCUMENTO.DNI, "30111222")).thenReturn(candidato(1, "30111222"));

        ResultadoImportacionDTO r = importar("""
                200;Copia;Juan;30111222;DNI;1985-03-12;H;;;;False
                X;A;B;1;DNI;;;;;;False
                0;A;B;1;DNI;;;;;;False
                5;A;B;1;XX;;;;;;False
                5;A;B;1;DNI;12/05/2000;;;;;False
                5;A;B;1;DNI;2999-01-01;;;;;False
                5;A;B;1;DNI;;Z;;;;False
                5;A;B;1;DNI;;;;;;QUIZAS
                5;A;B;1
                5;;B;1;DNI;;;;;;False
                """);

        assertThat(r.candidatosCreados()).isZero();
        assertThat(r.errores()).containsExactly(
                "Línea 2: el documento DNI 30111222 ya corresponde al candidato 1.",
                "Línea 3: el nro de candidato no es un número.",
                "Línea 4: el nro de candidato debe ser mayor que 0.",
                "Línea 5: el tipo de documento (DNI, LE, LC o PP) no es válido: XX.",
                "Línea 6: la fecha de nacimiento debe tener el formato aaaa-mm-dd.",
                "Línea 7: la fecha de nacimiento es posterior a hoy.",
                "Línea 8: el género (H o M) no es válido: Z.",
                "Línea 9: eliminado debe ser True o False.",
                "Línea 10: tiene 4 columnas y se esperaban 11.",
                "Línea 11: falta el apellido.");
        verify(candidatoDAO, never()).guardar(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void archivoVacioOConOtroEncabezado() {
        assertThatThrownBy(() -> gestor.importarCandidatos(new ImportarCandidatosEntradaDTO("v.csv", new byte[0])))
                .isInstanceOf(ArchivoInvalidoException.class).hasMessage("El archivo está vacío.");
        assertThatThrownBy(() -> gestor.importarCandidatos(new ImportarCandidatosEntradaDTO("o.csv",
                "a;b;c\n".getBytes(StandardCharsets.UTF_8))))
                .isInstanceOf(ArchivoInvalidoException.class).hasMessageContaining("no tiene el formato esperado");
    }

    @Test
    void busquedasDeCandidatos() {
        Candidato ana = candidato(16, "42000016");
        Candidato eliminado = candidato(17, "42000017");
        eliminado.setEliminado(true);
        when(candidatoDAO.buscarPorFiltros("GAR", null, null)).thenReturn(List.of(ana));
        when(candidatoDAO.buscarPorId(16)).thenReturn(ana);
        when(candidatoDAO.buscarPorTipoYNroDocumento(TIPODOCUMENTO.DNI, "42000016")).thenReturn(ana);
        when(candidatoDAO.buscarPorTipoYNroDocumento(TIPODOCUMENTO.DNI, "42000017")).thenReturn(eliminado);

        assertThat(gestor.buscarCandidatos(new FiltroCandidatoEntradaDTO("GAR", null, null)))
                .extracting(c -> c.getNroCandidato()).containsExactly(16);
        assertThat(gestor.obtenerCandidato(16)).isSameAs(ana);
        assertThat(gestor.obtenerPorDocumento(TIPODOCUMENTO.DNI, " 42000016 ")).isSameAs(ana);
        assertThat(gestor.obtenerPorDocumento(TIPODOCUMENTO.DNI, "42000017")).isNull();
        assertThat(gestor.obtenerPorDocumento(null, "1")).isNull();
        assertThat(gestor.obtenerPorDocumento(TIPODOCUMENTO.DNI, " ")).isNull();
    }
}
