package ar.edu.utn.frsf.gestionevaluaciones.dao;

import ar.edu.utn.frsf.gestionevaluaciones.entity.Puesto;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class PuestoDAO extends DAOGenerico<Puesto, String> {

    @Override
    protected Class<Puesto> getClaseEntidad() {
        return Puesto.class;
    }

    @Override
    protected void marcarEliminado(Puesto entidad) {
        entidad.setEliminado(true);
    }

    @Override
    public List<Puesto> buscarTodos() {
        return em.createQuery("SELECT p FROM Puesto p JOIN FETCH p.empresa ORDER BY p.nombre", Puesto.class)
                .getResultList();
    }

    /**
     * Puestos no eliminados. codigo con criterio "contiene"; nombre y empresa por igualdad
     * (vienen de listas desplegables). Los filtros vacíos no se aplican.
     */
    public List<Puesto> buscarPorFiltros(String codigo, String nombre, String empresa) {
        StringBuilder jpql = new StringBuilder(
                "SELECT p FROM Puesto p JOIN FETCH p.empresa e WHERE p.eliminado = false");
        if (tieneValor(codigo)) {
            jpql.append(" AND UPPER(p.codigo) LIKE :codigo");
        }
        if (tieneValor(nombre)) {
            jpql.append(" AND p.nombre = :nombre");
        }
        if (tieneValor(empresa)) {
            jpql.append(" AND e.nombre = :empresa");
        }
        jpql.append(" ORDER BY p.codigo");

        TypedQuery<Puesto> query = em.createQuery(jpql.toString(), Puesto.class);
        if (tieneValor(codigo)) {
            query.setParameter("codigo", "%" + codigo.toUpperCase() + "%");
        }
        if (tieneValor(nombre)) {
            query.setParameter("nombre", nombre);
        }
        if (tieneValor(empresa)) {
            query.setParameter("empresa", empresa);
        }
        return query.getResultList();
    }

    /** CU009: ya existe un puesto (vigente o dado de baja) con ese código. */
    public boolean existeCodigo(String codigo) {
        return buscarPorId(codigo) != null;
    }

    /** CU009: ya existe un puesto (vigente o dado de baja) con ese nombre, sin distinguir mayúsculas. */
    public boolean existeNombre(String nombre) {
        return em.createQuery("SELECT COUNT(e) FROM Puesto e WHERE UPPER(e.nombre) = :nombre", Long.class)
                .setParameter("nombre", nombre == null ? "" : nombre.trim().toUpperCase())
                .getSingleResult() > 0;
    }
}
