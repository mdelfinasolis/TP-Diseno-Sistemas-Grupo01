package ar.edu.utn.frsf.gestionevaluaciones.control;

import ar.edu.utn.frsf.gestionevaluaciones.dao.OpcionRespuestaDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroOpcionRespuestaEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.ItemOpcionEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.OpcionRespuestaEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.OpcionRespuesta;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Pruebas unitarias de GestorOpcionesRespuesta (CU021, CU024 y CU029). */
@ExtendWith(MockitoExtension.class)
class GestorOpcionesRespuestaTest {

    @Mock
    private OpcionRespuestaDAO opcionRespuestaDAO;
    @InjectMocks
    private GestorOpcionesRespuesta gestor;

    private static List<ItemOpcionEntradaDTO> items(Object... ordenYDescripcion) {
        ItemOpcionEntradaDTO[] lista = new ItemOpcionEntradaDTO[ordenYDescripcion.length / 2];
        for (int i = 0; i < lista.length; i++) {
            lista[i] = new ItemOpcionEntradaDTO((Integer) ordenYDescripcion[2 * i], (String) ordenYDescripcion[2 * i + 1]);
        }
        return Arrays.asList(lista);
    }

    private static OpcionRespuesta frecuencia() {
        OpcionRespuesta o = new OpcionRespuesta("FRECUENCIA", "ESCALA");
        o.agregarItem(1, "NUNCA");
        o.agregarItem(2, "SIEMPRE");
        return o;
    }

    @Test
    void creaLaOpcionConSusItems() {
        MensajeSalidaDTO mensaje = gestor.crearOpcion(new OpcionRespuestaEntradaDTO(" sí o no ", "binaria",
                items(2, "no", 1, "sí")));

        assertThat(mensaje.getDescripcion()).isEqualTo("La opción SÍ O NO se ha creado correctamente. ¿Desea cargar otra?");
        ArgumentCaptor<OpcionRespuesta> guardada = ArgumentCaptor.forClass(OpcionRespuesta.class);
        verify(opcionRespuestaDAO).guardar(guardada.capture());
        assertThat(guardada.getValue().getItems()).extracting(i -> i.getDescripcion()).containsExactly("NO", "SÍ");
        assertThat(guardada.getValue().getItem(1).getDescripcion()).isEqualTo("SÍ");
    }

    @Test
    void informaTodasLasOmisiones() {
        MensajeSalidaDTO mensaje = gestor.crearOpcion(new OpcionRespuestaEntradaDTO(null, " ", items(null, "")));
        assertThat(mensaje.getErrores()).containsExactly(
                "Falta ingresar el nombre.",
                "Falta ingresar la descripción.",
                "Debe ingresar al menos 2 opciones.",
                "Todas las opciones deben tener orden de visualización.",
                "Falta ingresar la descripción de la opción sin orden.");
        verify(opcionRespuestaDAO, never()).guardar(any());
    }

    @Test
    void nombreExistenteOrdenNoConsecutivoYDescripcionRepetida() {
        when(opcionRespuestaDAO.buscarPorId("ACUERDO")).thenReturn(frecuencia());
        MensajeSalidaDTO mensaje = gestor.crearOpcion(new OpcionRespuestaEntradaDTO("acuerdo", "x",
                items(1, "A", 3, "a")));
        assertThat(mensaje.getErrores()).containsExactly(
                "La opción de respuesta ACUERDO ya existe.",
                "El orden de visualización debe ser consecutivo (1, 2, 3, ...).",
                "La descripción de una opción está más de una vez en la opción de respuesta.");
    }

    @Test
    void validaLongitudesYOrdenRepetido() {
        List<String> errores = gestor.validarDatos(new OpcionRespuestaEntradaDTO("N".repeat(101), "D", items(1, "X".repeat(101), 2, "B")));
        assertThat(errores).containsExactly("El nombre supera los 100 caracteres.",
                "La descripción de la opción 1 supera los 100 caracteres.");
        assertThat(gestor.validarOrdenConsecutivo(items(1, "A", 1, "B"))).isFalse();
        assertThat(gestor.validarOrdenConsecutivo(items(3, "A", 1, "B", 2, "C"))).isTrue();
        assertThat(gestor.validarNombreUnico(" ")).isTrue();
    }

    @Test
    void buscaPorNombreYDevuelveElDetalle() {
        when(opcionRespuestaDAO.buscarPorNombre("FREC")).thenReturn(List.of(frecuencia()));
        when(opcionRespuestaDAO.buscarPorNombre(null)).thenReturn(List.of(frecuencia()));
        when(opcionRespuestaDAO.buscarPorId("FRECUENCIA")).thenReturn(frecuencia());
        when(opcionRespuestaDAO.buscarOpcional("FRECUENCIA")).thenReturn(Optional.of(frecuencia()));
        when(opcionRespuestaDAO.buscarOpcional("NO EXISTE")).thenReturn(Optional.empty());

        assertThat(gestor.buscarOpciones(new FiltroOpcionRespuestaEntradaDTO("FREC")))
                .extracting(o -> o.getNombre()).containsExactly("FRECUENCIA");
        assertThat(gestor.buscarOpciones(null)).hasSize(1);
        assertThat(gestor.listarOpciones()).hasSize(1);
        assertThat(gestor.obtenerDetalleOpcion("FRECUENCIA").orElseThrow().getItems()).hasSize(2);
        assertThat(gestor.obtenerDetalleOpcion("NO EXISTE")).isEmpty();
        assertThat(gestor.obtenerOpcionRespuesta(null)).isNull();
        assertThat(gestor.obtenerOpcionRespuesta("FRECUENCIA").obtenerIdentificador()).isEqualTo("FRECUENCIA");
    }

    @Test
    void opcionEliminadaNoTieneDetalle() {
        OpcionRespuesta eliminada = frecuencia();
        eliminada.setEliminada(true);
        when(opcionRespuestaDAO.buscarOpcional("FRECUENCIA")).thenReturn(Optional.of(eliminada));
        assertThat(gestor.obtenerDetalleOpcion("FRECUENCIA")).isEmpty();
    }
}
