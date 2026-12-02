package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import ar.edu.utn.frsf.gestionevaluaciones.control.GestorCompetencias;
import ar.edu.utn.frsf.gestionevaluaciones.control.GestorFactores;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FactorEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroFactorEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CompetenciaListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.FactorListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * CU017 - Dar de alta Factor. Al elegir la competencia se muestran sus factores ordenados y los números
 * de orden libres (mecanismo para gestionar el orden del factor dentro de la competencia).
 */
@RestController
@RequestMapping("/api/factores")
@Tag(name = "CU017 - Dar de alta factor")
public class PantallaAltaFactor {

    private final GestorFactores gestorFactores;
    private final GestorCompetencias gestorCompetencias;

    public PantallaAltaFactor(GestorFactores gestorFactores, GestorCompetencias gestorCompetencias) {
        this.gestorFactores = gestorFactores;
        this.gestorCompetencias = gestorCompetencias;
    }

    /** Paso 1: lista de competencias. */
    @GetMapping("/competencias")
    @Operation(summary = "Competencias vigentes para la lista de selección")
    public List<CompetenciaListadoDTO> abrir() {
        return gestorCompetencias.listarCompetencias();
    }

    /** Factores existentes de la competencia, ordenados por nro de orden. */
    @GetMapping
    @Operation(summary = "Factores vigentes de la competencia, ordenados")
    public List<FactorListadoDTO> seleccionarCompetencia(@RequestParam String codigoCompetencia) {
        return gestorFactores.buscarFactores(new FiltroFactorEntradaDTO(codigoCompetencia, ""));
    }

    /** Números de orden libres en la competencia (huecos y el siguiente al último). */
    @GetMapping("/ordenes-disponibles")
    @Operation(summary = "Números de orden disponibles en la competencia")
    public List<Integer> listarOrdenesDisponibles(@RequestParam String codigoCompetencia) {
        return gestorFactores.listarOrdenesDisponibles(codigoCompetencia);
    }

    /** Paso 2: botón Aceptar. Responde 201 con el mensaje de éxito o 400 con TODOS los errores. */
    @PostMapping
    @Operation(summary = "Registra un nuevo factor en la competencia")
    public ResponseEntity<MensajeSalidaDTO> aceptar(@RequestBody FactorEntradaDTO datos) {
        return Respuestas.segunTipo(gestorFactores.crearFactor(datos));
    }
}
