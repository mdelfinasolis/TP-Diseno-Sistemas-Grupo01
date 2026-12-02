package ar.edu.utn.frsf.gestionevaluaciones.dao;

import ar.edu.utn.frsf.gestionevaluaciones.entity.Factor;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class FactorDAO extends DAOGenerico<Factor, String> {

    @Override
    protected Class<Factor> getClaseEntidad() {
        return Factor.class;
    }

    @Override
    protected void marcarEliminado(Factor entidad) {
        entidad.setEliminado(true);
    }

    @Override
    public List<Factor> buscarTodos() {
        return em.createQuery("SELECT f FROM Factor f JOIN FETCH f.competencia ORDER BY f.nroOrden", Factor.class)
                .getResultList();
    }

    /**
     * Factores no eliminados filtrados por código de competencia (igualdad) y nombre ("contiene").
     * Los filtros vacíos no se aplican.
     */
    public List<Factor> buscarPorFiltros(String competencia, String nombre) {
        StringBuilder jpql = new StringBuilder(
                "SELECT f FROM Factor f JOIN FETCH f.competencia c WHERE f.eliminado = false");
        if (tieneValor(competencia)) {
            jpql.append(" AND c.codigo = :competencia");
        }
        if (tieneValor(nombre)) {
            jpql.append(" AND UPPER(f.nombre) LIKE :nombre");
        }
        jpql.append(" ORDER BY f.nroOrden, f.nombre");

        TypedQuery<Factor> query = em.createQuery(jpql.toString(), Factor.class);
        if (tieneValor(competencia)) {
            query.setParameter("competencia", competencia);
        }
        if (tieneValor(nombre)) {
            query.setParameter("nombre", "%" + nombre.toUpperCase() + "%");
        }
        return query.getResultList();
    }

    /** CU017: ya existe un factor (vigente o dado de baja) con ese código. */
    public boolean existeCodigo(String codigo) {
        return buscarPorId(codigo) != null;
    }

    /** CU017: la competencia ya tiene un factor vigente con ese nombre. */
    public boolean existeNombre(String nombre, String competencia) {
        return em.createQuery("SELECT COUNT(e) FROM Factor e WHERE e.eliminado = false AND e.competencia.codigo = :competencia AND UPPER(e.nombre) = :nombre", Long.class)
                .setParameter("competencia", competencia)
                .setParameter("nombre", nombre == null ? "" : nombre.trim().toUpperCase())
                .getSingleResult() > 0;
    }

    /** CU017: la competencia ya tiene un factor vigente con ese número de orden. */
    public boolean existeNroOrden(String competencia, int nroOrden) {
        return em.createQuery("SELECT COUNT(e) FROM Factor e WHERE e.eliminado = false AND e.competencia.codigo = :competencia AND e.nroOrden = :orden", Long.class)
                .setParameter("competencia", competencia)
                .setParameter("orden", nroOrden)
                .getSingleResult() > 0;
    }
}
