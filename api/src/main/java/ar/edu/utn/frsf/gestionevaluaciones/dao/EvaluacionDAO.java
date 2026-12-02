package ar.edu.utn.frsf.gestionevaluaciones.dao;

import ar.edu.utn.frsf.gestionevaluaciones.entity.Evaluacion;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class EvaluacionDAO extends DAOGenerico<Evaluacion, Integer> {

    @Override
    protected Class<Evaluacion> getClaseEntidad() {
        return Evaluacion.class;
    }

    /** Evaluacion no tiene atributo de baja lógica en el diagrama de clases ni en el DER. */
    @Override
    protected void marcarEliminado(Evaluacion entidad) {
        throw new UnsupportedOperationException("Evaluacion no admite baja lógica en el modelo");
    }

    @Override
    public List<Evaluacion> buscarTodos() {
        return em.createQuery("SELECT e FROM Evaluacion e ORDER BY e.fechaCreacion", Evaluacion.class)
                .getResultList();
    }

    /** Evaluaciones de un puesto (por código), de la más antigua a la más reciente. */
    public List<Evaluacion> buscarPorPuesto(String puesto) {
        return em.createQuery(
                        "SELECT e FROM Evaluacion e WHERE e.puesto.codigo = :puesto"
                                + " ORDER BY e.fechaCreacion, e.id", Evaluacion.class)
                .setParameter("puesto", puesto)
                .getResultList();
    }
}
