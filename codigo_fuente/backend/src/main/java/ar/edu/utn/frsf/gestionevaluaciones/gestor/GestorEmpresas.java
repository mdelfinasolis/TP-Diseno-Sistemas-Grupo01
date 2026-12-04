package ar.edu.utn.frsf.gestionevaluaciones.gestor;

import ar.edu.utn.frsf.gestionevaluaciones.dao.EmpresaDAO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.EmpresaListadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Empresa;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Gestor de la entidad Empresa. */
@Service
@Transactional(readOnly = true)
public class GestorEmpresas {

    private final EmpresaDAO empresaDAO;

    public GestorEmpresas(EmpresaDAO empresaDAO) {
        this.empresaDAO = empresaDAO;
    }

    /** CU028: carga de la lista desplegable de empresas. */
    public List<EmpresaListadoDTO> listarEmpresas() {
        return empresaDAO.buscarTodos().stream()
                .map(this::crearEmpresaListadoDTO)
                .toList();
    }

    public Empresa obtenerEmpresa(int id) {
        return empresaDAO.buscarPorId(id);
    }

    public EmpresaListadoDTO crearEmpresaListadoDTO(Empresa empresa) {
        return new EmpresaListadoDTO(empresa.getId(), empresa.getNombre());
    }
}
