package ar.edu.utn.frsf.gestionevaluaciones.dao;

import ar.edu.utn.frsf.gestionevaluaciones.entity.OpcionRespuesta;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class OpcionRespuestaDAO extends DAOGenerico<OpcionRespuesta, String> {

    @Override
    protected Class<OpcionRespuesta> getClaseEntidad() {
        return OpcionRespuesta.class;
    }

    @Override
    protected void marcarEliminado(OpcionRespuesta entidad) {
        entidad.setEliminada(true);
    }

    @Override
    public List<OpcionRespuesta> buscarTodos() {
        return em.createQuery("SELECT o FROM OpcionRespuesta o ORDER BY o.nombre", OpcionRespuesta.class)
                .getResultList();
    }

    /** CU024: opciones de respuesta vigentes cuyo nombre contiene el texto (vacío: todas). */
    public List<OpcionRespuesta> buscarPorNombre(String nombre) {
        StringBuilder jpql = new StringBuilder("SELECT o FROM OpcionRespuesta o WHERE o.eliminada = false");
        if (tieneValor(nombre)) {
            jpql.append(" AND UPPER(o.nombre) LIKE :nombre");
        }
        jpql.append(" ORDER BY o.nombre");
        TypedQuery<OpcionRespuesta> query = em.createQuery(jpql.toString(), OpcionRespuesta.class);
        if (tieneValor(nombre)) {
            query.setParameter("nombre", "%" + nombre.trim().toUpperCase() + "%");
        }
        return query.getResultList();
    }
}
