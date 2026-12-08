package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import ar.edu.utn.frsf.gestionevaluaciones.control.GestorCompetencias;
import ar.edu.utn.frsf.gestionevaluaciones.control.GestorEmpresas;
import ar.edu.utn.frsf.gestionevaluaciones.control.GestorPuestos;
import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.PuestoEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.CompetenciaListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.EmpresaListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** CU009 - Dar de alta Puesto o función: empresa y características del puesto (competencias y ponderación). */
@RestController
@RequestMapping("/api/puestos")
@Tag(name = "CU009 - Dar de alta puesto")
public class PantallaAltaPuesto {

    private final GestorPuestos gestorPuestos;
    private final GestorEmpresas gestorEmpresas;
    private final GestorCompetencias gestorCompetencias;

    public PantallaAltaPuesto(GestorPuestos gestorPuestos, GestorEmpresas gestorEmpresas,
                              GestorCompetencias gestorCompetencias) {
        this.gestorPuestos = gestorPuestos;
        this.gestorEmpresas = gestorEmpresas;
        this.gestorCompetencias = gestorCompetencias;
    }

    /** Paso 1: lista de empresas. */
    @GetMapping("/empresas")
    @Operation(summary = "Empresas para la lista de selección")
    public List<EmpresaListadoDTO> abrir() {
        return gestorEmpresas.listarEmpresas();
    }

    /** Paso 1: competencias que pueden agregarse a las características del puesto. */
    @GetMapping("/competencias")
    @Operation(summary = "Competencias vigentes para las características del puesto")
    public List<CompetenciaListadoDTO> listarCompetencias() {
        return gestorCompetencias.listarCompetencias();
    }

    /** Paso 2: botón Aceptar. Responde 201 con el mensaje de éxito o 400 con TODOS los errores. */
    @PostMapping
    @Operation(summary = "Registra un nuevo puesto con sus competencias y ponderaciones")
    public ResponseEntity<MensajeSalidaDTO> aceptar(@RequestBody PuestoEntradaDTO datos) {
        return Respuestas.segunTipo(gestorPuestos.crearPuesto(datos));
    }
}
