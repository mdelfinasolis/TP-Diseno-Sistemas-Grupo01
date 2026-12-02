package ar.edu.utn.frsf.gestionevaluaciones.dao;

import ar.edu.utn.frsf.gestionevaluaciones.entity.Competencia;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class CompetenciaDAO extends DAOGenerico<Competencia, String> {

    @Override
    protected Class<Competencia> getClaseEntidad() {
        return Competencia.class;
    }

    @Override
    protected void marcarEliminado(Competencia entidad) {
        entidad.setEliminada(true);
    }

    @Override
    public List<Competencia> buscarTodos() {
        return em.createQuery("SELECT c FROM Competencia c ORDER BY c.nombre", Competencia.class)
                .getResultList();
    }

    /** CU013: ya existe una competencia (vigente o dada de baja) con ese código. */
    public boolean existeCodigo(String codigo) {
        return buscarPorId(codigo) != null;
    }

    /** CU013: ya existe una competencia (vigente o dada de baja) con ese nombre, sin distinguir mayúsculas. */
    public boolean existeNombre(String nombre) {
        return em.createQuery("SELECT COUNT(e) FROM Competencia e WHERE UPPER(e.nombre) = :nombre", Long.class)
                .setParameter("nombre", nombre == null ? "" : nombre.trim().toUpperCase())
                .getSingleResult() > 0;
    }
}
