package ar.edu.utn.frsf.gestionevaluaciones.controller;

import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroFactorEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.FactorListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.gestor.GestorFactores;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Peticiones de la API sobre Factor. */
@RestController
@RequestMapping("/api/factores")
public class FactorController {

    private final GestorFactores gestorFactores;

    public FactorController(GestorFactores gestorFactores) {
        this.gestorFactores = gestorFactores;
    }

    /** GET /api/factores?codigoCompetencia=C01: factores de la competencia elegida (CU020 y CU021). */
    @GetMapping
    public List<FactorListadoDTO> buscarFactores(@RequestParam(required = false) String codigoCompetencia) {
        if (codigoCompetencia == null || codigoCompetencia.isBlank()) {
            return List.of();
        }
        return gestorFactores.buscarFactores(new FiltroFactorEntradaDTO(codigoCompetencia, ""));
    }
}
