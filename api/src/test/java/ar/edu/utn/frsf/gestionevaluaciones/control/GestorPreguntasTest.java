package ar.edu.utn.frsf.gestionevaluaciones.control;

import ar.edu.utn.frsf.gestionevaluaciones.dao.PreguntaDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroPreguntaEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.PonderacionItemEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.PreguntaEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.PreguntaDetalleDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.ACCIONAUDITORIA;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Competencia;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Factor;
import ar.edu.utn.frsf.gestionevaluaciones.entity.OpcionRespuesta;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Pregunta;
import ar.edu.utn.frsf.gestionevaluaciones.entity.PreguntaItemPonderacion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Pruebas unitarias de GestorPreguntas (CU020, CU021, CU022 y CU023) con los colaboradores simulados. */
@ExtendWith(MockitoExtension.class)
class GestorPreguntasTest {

    @Mock
    private PreguntaDAO preguntaDAO;
    @Mock
    private GestorFactores gestorFactores;
    @Mock
    private GestorOpcionesRespuesta gestorOpcionesRespuesta;
    @Mock
    private GestorAuditoria gestorAuditoria;
    @InjectMocks
    private GestorPreguntas gestor;

    private Factor factor;
    private OpcionRespuesta frecuencia;

    @BeforeEach
    void crearDatos() {
        factor = new Factor("F01", "TOMA DE DECISIONES", "D", 1, new Competencia("C01", "LIDERAZGO", "L"));
        frecuencia = new OpcionRespuesta("FRECUENCIA", "ESCALA");
        frecuencia.agregarItem(1, "NUNCA");
        frecuencia.agregarItem(2, "A VECES");
        frecuencia.agregarItem(3, "SIEMPRE");
    }

    private static PreguntaEntradaDTO datos(String nombre, String enunciado, double... ponderaciones) {
        PreguntaEntradaDTO d = new PreguntaEntradaDTO();
        d.setNombre(nombre);
        d.setEnunciado(enunciado);
        d.setCodigoFactor("F01");
        d.setNombreOpcionRespuesta("FRECUENCIA");
        for (int i = 0; i < ponderaciones.length; i++) {
            d.getPonderaciones().add(new PonderacionItemEntradaDTO(i + 1, ponderaciones[i]));
        }
        return d;
    }

    private Pregunta preguntaExistente() {
        Pregunta p = new Pregunta("DECIDIR", "¿DECIDE?", null, factor, frecuencia);
        p.setCodigo("P001");
        p.agregarPonderacion(new PreguntaItemPonderacion(p, frecuencia.getItem(1), 0));
        p.agregarPonderacion(new PreguntaItemPonderacion(p, frecuencia.getItem(2), 4));
        p.agregarPonderacion(new PreguntaItemPonderacion(p, frecuencia.getItem(3), 6));
        return p;
    }

    @Nested
    class CU021Alta {

        @Test
        void registraLaPreguntaConSusPonderaciones() {
            when(preguntaDAO.existeEnFactor("F01", "NUEVA", "¿TEXTO?")).thenReturn(false);
            when(gestorFactores.obtenerFactor("F01")).thenReturn(factor);
            when(gestorOpcionesRespuesta.obtenerOpcionRespuesta("FRECUENCIA")).thenReturn(frecuencia);

            MensajeSalidaDTO mensaje = gestor.crearPregunta(datos("NUEVA", "¿TEXTO?", 0, 5, 5));

            assertThat(mensaje.getTipo()).isEqualTo(MensajeSalidaDTO.EXITO);
            ArgumentCaptor<Pregunta> guardada = ArgumentCaptor.forClass(Pregunta.class);
            verify(preguntaDAO).guardar(guardada.capture());
            assertThat(guardada.getValue().getPonderaciones()).hasSize(3);
            assertThat(guardada.getValue().getPonderacion(frecuencia.getItem(2))).isEqualTo(5.0);
        }

        @Test
        void acumulaTodasLasOmisionesYLosErroresDePonderacion() {
            PreguntaEntradaDTO vacia = new PreguntaEntradaDTO();
            vacia.getPonderaciones().add(new PonderacionItemEntradaDTO(1, -1));

            MensajeSalidaDTO mensaje = gestor.crearPregunta(vacia);

            assertThat(mensaje.getErrores()).hasSize(6)
                    .contains("Las ponderaciones deben ser 0 o positivas.", "Las ponderaciones deben sumar 10 puntos (suman -1).");
            verifyNoInteractions(preguntaDAO);
        }

        @Test
        void informaLongitudesMaximas() {
            List<String> errores = gestor.validarDatos(datos("N".repeat(101), "E".repeat(501), 10));
            assertThat(errores).containsExactly("El nombre de la pregunta supera los 100 caracteres.",
                    "La pregunta supera los 500 caracteres.");
        }

        @Test
        void preguntaRepetidaEnElFactor() {
            when(preguntaDAO.existeEnFactor(anyString(), anyString(), anyString())).thenReturn(true);
            MensajeSalidaDTO mensaje = gestor.crearPregunta(datos("REPETIDA", "¿X?", 10));
            assertThat(mensaje.getErrores()).containsExactly(GestorPreguntas.MENSAJE_PREGUNTA_REPETIDA);
            assertThat(mensaje.getCampoConFoco()).isEqualTo("nombre");
        }

        @Test
        void factorUOpcionInexistentes() {
            when(gestorFactores.obtenerFactor("F01")).thenReturn(null);
            MensajeSalidaDTO mensaje = gestor.crearPregunta(datos("A", "B", 10));
            assertThat(mensaje.getErrores()).containsExactly("El factor o la opción de respuesta seleccionados no existen.");
        }

        @Test
        void itemQueNoPerteneceALaOpcion() {
            when(gestorFactores.obtenerFactor("F01")).thenReturn(factor);
            when(gestorOpcionesRespuesta.obtenerOpcionRespuesta("FRECUENCIA")).thenReturn(frecuencia);
            MensajeSalidaDTO mensaje = gestor.crearPregunta(datos("A", "B", 0, 0, 0, 10));
            assertThat(mensaje.getErrores()).containsExactly("El ítem 4 no pertenece a la opción de respuesta.");
            verify(preguntaDAO, never()).guardar(any());
        }
    }

    @Nested
    class CU022Modificacion {

        @Test
        void devuelveElDetalleConLasPonderaciones() {
            when(preguntaDAO.buscarPorId("P001")).thenReturn(preguntaExistente());
            PreguntaDetalleDTO detalle = gestor.obtenerDetallePregunta("P001").orElseThrow();
            assertThat(detalle.nombreCompetencia()).isEqualTo("LIDERAZGO");
            assertThat(detalle.items()).extracting(i -> i.ponderacion()).containsExactly(0.0, 4.0, 6.0);
        }

        @Test
        void preguntaInexistenteOEliminadaNoTieneDetalle() {
            Pregunta eliminada = preguntaExistente();
            eliminada.setEliminada(true);
            when(preguntaDAO.buscarPorId("P001")).thenReturn(eliminada);
            assertThat(gestor.obtenerDetallePregunta("P001")).isEmpty();
            assertThat(gestor.obtenerDetallePregunta("P999")).isEmpty();
        }

        @Test
        void actualizaReutilizandoLasPonderacionesYRegistraLaAuditoria() {
            Pregunta pregunta = preguntaExistente();
            PreguntaItemPonderacion original = pregunta.getPonderaciones().get(1);
            when(preguntaDAO.buscarPorId("P001")).thenReturn(pregunta);
            when(gestorOpcionesRespuesta.obtenerOpcionRespuesta("FRECUENCIA")).thenReturn(frecuencia);
            PreguntaEntradaDTO cambios = datos("DECIDIR RÁPIDO", "¿DECIDE RÁPIDO?", 2, 3, 5);
            cambios.setCodigo("P001");
            cambios.setCodigoFactor("OTRO"); // la competencia y el factor no se modifican

            MensajeSalidaDTO mensaje = gestor.modificarPregunta(cambios, "LFERRARI");

            assertThat(mensaje.getDescripcion()).isEqualTo("La operación ha culminado con éxito");
            assertThat(pregunta.getNombre()).isEqualTo("DECIDIR RÁPIDO");
            assertThat(pregunta.getFactor()).isSameAs(factor);
            assertThat(pregunta.getPonderaciones()).contains(original);
            assertThat(original.getPonderacion()).isEqualTo(3.0);
            verify(preguntaDAO).modificar(pregunta);
            verify(gestorAuditoria).registrar("LFERRARI", ACCIONAUDITORIA.MODIFICACION, pregunta);
        }

        @Test
        void preguntaRepetidaEnElFactorExcluyendoLaPropia() {
            when(preguntaDAO.buscarPorId("P001")).thenReturn(preguntaExistente());
            when(preguntaDAO.existeEnFactorExcluyendo("F01", "OTRA", "¿OTRA?", "P001")).thenReturn(true);
            PreguntaEntradaDTO cambios = datos("OTRA", "¿OTRA?", 10);
            cambios.setCodigo("P001");

            MensajeSalidaDTO mensaje = gestor.modificarPregunta(cambios, "LFERRARI");

            assertThat(mensaje.getCampoConFoco()).isEqualTo("nombre");
            verifyNoInteractions(gestorAuditoria);
        }

        @Test
        void validaLosDatosYLaExistencia() {
            PreguntaEntradaDTO sinCodigo = datos("A", "B", 10);
            assertThat(gestor.modificarPregunta(sinCodigo, "U").getErrores()).containsExactly("La pregunta no existe en el sistema.");

            when(preguntaDAO.buscarPorId("P001")).thenReturn(preguntaExistente());
            PreguntaEntradaDTO blanqueada = datos("", "", 4);
            blanqueada.setCodigo("P001");
            assertThat(gestor.modificarPregunta(blanqueada, "U").getErrores()).hasSize(3);

            PreguntaEntradaDTO opcionInexistente = datos("A", "B", 10);
            opcionInexistente.setCodigo("P001");
            assertThat(gestor.modificarPregunta(opcionInexistente, "U").getErrores())
                    .containsExactly("La opción de respuesta seleccionada no existe.");

            when(gestorOpcionesRespuesta.obtenerOpcionRespuesta("FRECUENCIA")).thenReturn(frecuencia);
            PreguntaEntradaDTO itemInvalido = datos("A", "B", 0, 0, 0, 10);
            itemInvalido.setCodigo("P001");
            assertThat(gestor.modificarPregunta(itemInvalido, "U").getErrores())
                    .containsExactly("El ítem 4 no pertenece a la opción de respuesta.");
            verify(preguntaDAO, never()).modificar(any());
        }
    }

    @Nested
    class CU023Baja {

        @Test
        void bajaLogicaConAuditoria() {
            Pregunta pregunta = preguntaExistente();
            when(preguntaDAO.buscarPorId("P001")).thenReturn(pregunta);

            MensajeSalidaDTO mensaje = gestor.darDeBajaPregunta("P001", "TBIANCHI");

            assertThat(mensaje.getDescripcion()).isEqualTo("Los datos de la pregunta DECIDIR han sido eliminados del sistema.");
            verify(preguntaDAO).eliminarLogico("P001");
            verify(gestorAuditoria).registrar("TBIANCHI", ACCIONAUDITORIA.BAJA, pregunta);
        }

        @Test
        void preguntaInexistente() {
            assertThat(gestor.darDeBajaPregunta("P999", "U").esError()).isTrue();
            assertThat(gestor.darDeBajaPregunta(" ", "U").esError()).isTrue();
            verify(preguntaDAO, never()).eliminarLogico(anyString());
        }
    }

    @Nested
    class Consultas {

        @Test
        void buscarPreguntasArmaElListado() {
            when(preguntaDAO.buscarPorFiltros("C01", null, "DEC")).thenReturn(List.of(preguntaExistente()));
            assertThat(gestor.buscarPreguntas(new FiltroPreguntaEntradaDTO("C01", null, "DEC")))
                    .singleElement()
                    .satisfies(p -> {
                        assertThat(p.getCodigo()).isEqualTo("P001");
                        assertThat(p.getCompetencia()).isEqualTo("LIDERAZGO");
                    });
        }

        @Test
        void delegaLasConsultasAlDAO() {
            Pregunta pregunta = preguntaExistente();
            when(preguntaDAO.contarPorFactores(List.of("F01"))).thenReturn(Map.of("F01", 3));
            when(preguntaDAO.buscarPorFactor("F01")).thenReturn(List.of(pregunta));
            when(preguntaDAO.buscarPorId("P001")).thenReturn(pregunta);
            assertThat(gestor.contarPreguntasPorFactor(List.of("F01"))).containsEntry("F01", 3);
            assertThat(gestor.buscarPorFactor("F01")).containsExactly(pregunta);
            assertThat(gestor.obtenerPregunta("P001")).isSameAs(pregunta);
            assertThat(Optional.of(pregunta.obtenerTipoEntidad())).contains("PREGUNTA");
        }

        @Test
        void sinPonderacionesNoHayErroresDePonderacion() {
            assertThat(gestor.validarPonderaciones(List.of())).isEmpty();
            assertThat(gestor.validarPonderaciones(null)).isEmpty();
            assertThat(gestor.validarPonderaciones(List.of(new PonderacionItemEntradaDTO(1, 7.5))))
                    .containsExactly("Las ponderaciones deben sumar 10 puntos (suman 7.5).");
        }
    }
}
