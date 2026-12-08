package ar.edu.utn.frsf.gestionevaluaciones.dao;

import ar.edu.utn.frsf.gestionevaluaciones.entity.Empresa;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class EmpresaDAO extends DAOGenerico<Empresa, Integer> {

    @Override
    protected Class<Empresa> getClaseEntidad() {
        return Empresa.class;
    }

    /** Empresa no tiene atributo de baja lógica en el diagrama de clases ni en el DER. */
    @Override
    protected void marcarEliminado(Empresa entidad) {
        throw new UnsupportedOperationException("Empresa no admite baja lógica en el modelo");
    }

    @Override
    public List<Empresa> buscarTodos() {
        return em.createQuery("SELECT e FROM Empresa e ORDER BY e.nombre", Empresa.class)
                .getResultList();
    }
}
