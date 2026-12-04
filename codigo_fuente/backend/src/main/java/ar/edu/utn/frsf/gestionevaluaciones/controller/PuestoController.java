package ar.edu.utn.frsf.gestionevaluaciones.controller;

import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.FiltroPuestoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CompetenciaRequeridaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.PuestoListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.gestor.GestorPuestos;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Peticiones de la API sobre Puesto (función): búsqueda y competencias requeridas. */
@RestController
@RequestMapping("/api/puestos")
public class PuestoController {

    private final GestorPuestos gestorPuestos;

    public PuestoController(GestorPuestos gestorPuestos) {
        this.gestorPuestos = gestorPuestos;
    }

    /** GET /api/puestos?codigo&amp;nombre&amp;empresa: funciones de CU025 (paso 7) y lista desplegable de CU028. */
    @GetMapping
    public List<PuestoListadoDTO> buscarPuestos(@RequestParam(required = false) String codigo,
                                                @RequestParam(required = false) String nombre,
                                                @RequestParam(required = false) String empresa) {
        return gestorPuestos.buscarPuestos(new FiltroPuestoEntradaDTO(codigo, nombre, empresa));
    }

    /** GET /api/puestos/{codigo}/competencias: CU025 paso 9, con la indicación de si cada una es evaluable. */
    @GetMapping("/{codigo}/competencias")
    public List<CompetenciaRequeridaDTO> listarCompetenciasRequeridas(@PathVariable String codigo) {
        return gestorPuestos.listarCompetenciasRequeridas(codigo);
    }
}
