package ar.edu.utn.frsf.gestionevaluaciones.control;

import ar.edu.utn.frsf.gestionevaluaciones.dao.RegistroAuditoriaDAO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.ACCIONAUDITORIA;
import ar.edu.utn.frsf.gestionevaluaciones.entity.RegistroAuditoria;
import ar.edu.utn.frsf.gestionevaluaciones.interfaces.IAuditable;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Pruebas unitarias de la fachada de auditoría. */
class GestorAuditoriaTest {

    @Test
    void registraUsuarioFechaHoraAccionYEntidad() {
        RegistroAuditoriaDAO dao = mock(RegistroAuditoriaDAO.class);
        ZoneId zona = ZoneId.of("America/Argentina/Buenos_Aires");
        Clock reloj = Clock.fixed(Instant.parse("2026-12-02T13:30:00Z"), zona);
        IAuditable pregunta = mock(IAuditable.class);
        when(pregunta.obtenerTipoEntidad()).thenReturn("PREGUNTA");
        when(pregunta.obtenerIdentificador()).thenReturn("P001");

        new GestorAuditoria(dao, reloj).registrar("LFERRARI", ACCIONAUDITORIA.BAJA, pregunta);

        ArgumentCaptor<RegistroAuditoria> registro = ArgumentCaptor.forClass(RegistroAuditoria.class);
        verify(dao).guardar(registro.capture());
        assertThat(registro.getValue().getUsuarioResponsable()).isEqualTo("LFERRARI");
        assertThat(registro.getValue().getFechaHora()).isEqualTo(LocalDateTime.of(2026, 12, 2, 10, 30));
        assertThat(registro.getValue().getAccion()).isEqualTo(ACCIONAUDITORIA.BAJA);
        assertThat(registro.getValue().getTipoEntidad()).isEqualTo("PREGUNTA");
        assertThat(registro.getValue().getIdentificadorEntidad()).isEqualTo("P001");
    }
}
