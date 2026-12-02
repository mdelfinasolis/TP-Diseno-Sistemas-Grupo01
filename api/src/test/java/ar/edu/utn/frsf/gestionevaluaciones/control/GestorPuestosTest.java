package ar.edu.utn.frsf.gestionevaluaciones.control;

import ar.edu.utn.frsf.gestionevaluaciones.dao.PuestoDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.CompetenciaPuestoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroPuestoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.PuestoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Competencia;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Empresa;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Puesto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Pruebas unitarias de GestorPuestos (CU009, CU025 y CU028). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GestorPuestosTest {

    @Mock
    private PuestoDAO puestoDAO;
    @Mock
    private GestorEmpresas gestorEmpresas;
    @Mock
    private GestorCompetencias gestorCompetencias;
    @InjectMocks
    private GestorPuestos gestor;

    private final Competencia trabajoEnEquipo = new Competencia("C02", "TRABAJO EN EQUIPO", "T");
    private final Competencia comunicacion = new Competencia("C03", "COMUNICACIÓN", "C");

    private static PuestoEntradaDTO puesto(String codigo, String nombre, Integer empresa, CompetenciaPuestoEntradaDTO... competencias) {
        return new PuestoEntradaDTO(codigo, nombre, "DESCRIPCIÓN", empresa, List.of(competencias));
    }

    private Empresa empresa() {
        Empresa empresa = mock(Empresa.class);
        when(empresa.getNombre()).thenReturn("FOLDER IT");
        return empresa;
    }

    @Test
    void creaElPuestoConSusCompetencias() {
        Empresa empresa = empresa();
        when(gestorEmpresas.obtenerEmpresa(1)).thenReturn(empresa);
        when(gestorCompetencias.obtenerCompetencia("C02")).thenReturn(trabajoEnEquipo);
        when(gestorCompetencias.obtenerCompetencia("C03")).thenReturn(comunicacion);

        MensajeSalidaDTO mensaje = gestor.crearPuesto(puesto("8080", "tester", 1,
                new CompetenciaPuestoEntradaDTO("c02", 6), new CompetenciaPuestoEntradaDTO("C03", 0)));

        assertThat(mensaje.getDescripcion()).isEqualTo("El puesto TESTER se ha creado correctamente. ¿Desea cargar otro?");
        ArgumentCaptor<Puesto> guardado = ArgumentCaptor.forClass(Puesto.class);
        verify(puestoDAO).guardar(guardado.capture());
        Puesto p = guardado.getValue();
        assertThat(p.getCodigo()).isEqualTo("8080");
        assertThat(p.getEmpresa()).isSameAs(empresa);
        assertThat(p.getCompetencias()).extracting(pc -> pc.getCompetencia().getCodigo(), pc -> pc.getPonderacionMinima())
                .containsExactly(org.assertj.core.groups.Tuple.tuple("C02", 6), org.assertj.core.groups.Tuple.tuple("C03", 0));
        assertThat(p.obtenerTipoEntidad()).isEqualTo("PUESTO");
    }

    @Test
    void informaTodasLasOmisiones() {
        MensajeSalidaDTO mensaje = gestor.crearPuesto(new PuestoEntradaDTO(null, "", null, null, null));
        assertThat(mensaje.getErrores()).containsExactly("Falta ingresar el código.", "Falta ingresar el nombre del puesto.",
                "Falta ingresar la descripción.", "Falta seleccionar la empresa.",
                "Falta agregar al menos una competencia con su ponderación.");
        verify(puestoDAO, never()).guardar(any());
    }

    @Test
    void codigoYNombreExistentesCompetenciasRepetidasYPonderacionesFueraDeRango() {
        when(puestoDAO.existeCodigo("1515")).thenReturn(true);
        when(puestoDAO.existeNombre("PROGRAMADOR")).thenReturn(true);
        when(gestorCompetencias.obtenerCompetencia("C02")).thenReturn(trabajoEnEquipo);

        MensajeSalidaDTO mensaje = gestor.crearPuesto(puesto("1515", "PROGRAMADOR", 9,
                new CompetenciaPuestoEntradaDTO("C02", 11), new CompetenciaPuestoEntradaDTO("C02", -1),
                new CompetenciaPuestoEntradaDTO(null, null)));

        assertThat(mensaje.getErrores()).contains(
                "Ya existe un puesto con el código 1515.",
                "Ya existe un puesto con el nombre PROGRAMADOR.",
                "La empresa seleccionada no existe.",
                "La ponderación de la competencia C02 debe estar entre 0 y 10.",
                "Falta seleccionar la competencia en una de las características del puesto.",
                "Falta ingresar la ponderación de la competencia .");
        assertThat(mensaje.getErrores()).anyMatch(e -> e.startsWith("La competencia C02 está más de una vez"));
    }

    @Test
    void competenciaInexistenteOEliminada() {
        when(gestorEmpresas.obtenerEmpresa(1)).thenReturn(mock(Empresa.class));
        Competencia eliminada = new Competencia("C99", "NEGOCIACIÓN", "N");
        eliminada.setEliminada(true);
        when(gestorCompetencias.obtenerCompetencia("C99")).thenReturn(eliminada);

        MensajeSalidaDTO mensaje = gestor.crearPuesto(puesto("1", "X", 1,
                new CompetenciaPuestoEntradaDTO("C99", 5), new CompetenciaPuestoEntradaDTO("C77", 5)));

        assertThat(mensaje.getErrores()).containsExactly("La competencia C99 no existe.", "La competencia C77 no existe.");
    }

    @Test
    void listadosYCompetenciasRequeridas() {
        Empresa empresa = empresa();
        Puesto puesto = new Puesto("1515", "PROGRAMADOR", "D", empresa);
        puesto.agregarCompetencia(comunicacion, 4);
        puesto.agregarCompetencia(trabajoEnEquipo, 6);
        Puesto dadoDeBaja = new Puesto("9999", "BAJA", "D", empresa);
        dadoDeBaja.setEliminado(true);
        when(puestoDAO.buscarTodos()).thenReturn(List.of(puesto, dadoDeBaja));
        when(puestoDAO.buscarPorFiltros("15", null, null)).thenReturn(List.of(puesto));
        when(puestoDAO.buscarPorId("1515")).thenReturn(puesto);

        assertThat(gestor.listarPuestos()).extracting(p -> p.getCodigo()).containsExactly("1515");
        assertThat(gestor.buscarPuestos(new FiltroPuestoEntradaDTO("15", null, null))).hasSize(1);
        assertThat(gestor.obtenerPuesto("1515")).isSameAs(puesto);
        assertThat(gestor.listarCompetenciasRequeridas("1515")).extracting(c -> c.getCompetencia())
                .containsExactly("COMUNICACIÓN", "TRABAJO EN EQUIPO");
        assertThat(gestor.listarCompetenciasRequeridas("0000")).isEmpty();
        assertThat(gestor.validarCodigoUnico(null)).isTrue();
        assertThat(gestor.validarNombreUnico(" ")).isTrue();
    }
}
