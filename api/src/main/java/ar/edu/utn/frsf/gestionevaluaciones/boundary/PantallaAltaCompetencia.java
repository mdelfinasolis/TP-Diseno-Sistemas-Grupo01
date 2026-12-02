package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import ar.edu.utn.frsf.gestionevaluaciones.control.GestorCompetencias;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.CompetenciaEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** CU013 - Dar de alta Competencia: código, nombre y descripción. */
@RestController
@RequestMapping("/api/competencias")
@Tag(name = "CU013 - Dar de alta competencia")
public class PantallaAltaCompetencia {

    private final GestorCompetencias gestorCompetencias;

    public PantallaAltaCompetencia(GestorCompetencias gestorCompetencias) {
        this.gestorCompetencias = gestorCompetencias;
    }

    /** Paso 2: botón Aceptar. Responde 201 con el mensaje de éxito o 400 con TODOS los errores. */
    @PostMapping
    @Operation(summary = "Registra una nueva competencia")
    public ResponseEntity<MensajeSalidaDTO> aceptar(@RequestBody CompetenciaEntradaDTO datos) {
        return Respuestas.segunTipo(gestorCompetencias.crearCompetencia(datos));
    }
}
