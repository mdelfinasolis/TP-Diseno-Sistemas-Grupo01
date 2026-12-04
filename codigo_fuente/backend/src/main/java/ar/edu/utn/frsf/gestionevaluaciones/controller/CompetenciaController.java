package ar.edu.utn.frsf.gestionevaluaciones.controller;

import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CompetenciaListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.gestor.GestorCompetencias;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Peticiones de la API sobre Competencia. */
@RestController
@RequestMapping("/api/competencias")
public class CompetenciaController {

    private final GestorCompetencias gestorCompetencias;

    public CompetenciaController(GestorCompetencias gestorCompetencias) {
        this.gestorCompetencias = gestorCompetencias;
    }

    /** GET /api/competencias: lista desplegable de CU020 y CU021. */
    @GetMapping
    public List<CompetenciaListadoDTO> listarCompetencias() {
        return gestorCompetencias.listarCompetencias();
    }
}
