package ar.edu.utn.frsf.gestionevaluaciones.controller;

import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.EmpresaListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.gestor.GestorEmpresas;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Peticiones de la API sobre Empresa. */
@RestController
@RequestMapping("/api/empresas")
public class EmpresaController {

    private final GestorEmpresas gestorEmpresas;

    public EmpresaController(GestorEmpresas gestorEmpresas) {
        this.gestorEmpresas = gestorEmpresas;
    }

    /** GET /api/empresas: lista desplegable de CU028. */
    @GetMapping
    public List<EmpresaListadoDTO> listarEmpresas() {
        return gestorEmpresas.listarEmpresas();
    }
}
