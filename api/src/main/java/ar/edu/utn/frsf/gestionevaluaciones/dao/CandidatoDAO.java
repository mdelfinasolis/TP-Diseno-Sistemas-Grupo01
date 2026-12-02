package ar.edu.utn.frsf.gestionevaluaciones.dao;

import ar.edu.utn.frsf.gestionevaluaciones.entity.Candidato;
import ar.edu.utn.frsf.gestionevaluaciones.entity.TIPODOCUMENTO;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class CandidatoDAO extends DAOGenerico<Candidato, Integer> {

    @Override
    protected Class<Candidato> getClaseEntidad() {
        return Candidato.class;
    }

    @Override
    protected void marcarEliminado(Candidato entidad) {
        entidad.setEliminado(true);
    }

    @Override
    public List<Candidato> buscarTodos() {
        return buscarPorFiltros(null, null, null);
    }

    /**
     * Candidatos no eliminados. Apellido y nombre con criterio "contiene"; número de candidato por igualdad.
     * Los filtros vacíos no se aplican.
     */
    public List<Candidato> buscarPorFiltros(String apellido, String nombre, Integer nroCandidato) {
        StringBuilder jpql = new StringBuilder("SELECT c FROM Candidato c WHERE c.eliminado = false");
        if (tieneValor(apellido)) {
            jpql.append(" AND UPPER(c.apellido) LIKE :apellido");
        }
        if (tieneValor(nombre)) {
            jpql.append(" AND UPPER(c.nombre) LIKE :nombre");
        }
        if (nroCandidato != null) {
            jpql.append(" AND c.nroCandidato = :nroCandidato");
        }
        jpql.append(" ORDER BY c.apellido, c.nombre, c.nroCandidato");

        TypedQuery<Candidato> query = em.createQuery(jpql.toString(), Candidato.class);
        if (tieneValor(apellido)) {
            query.setParameter("apellido", "%" + apellido.toUpperCase() + "%");
        }
        if (tieneValor(nombre)) {
            query.setParameter("nombre", "%" + nombre.toUpperCase() + "%");
        }
        if (nroCandidato != null) {
            query.setParameter("nroCandidato", nroCandidato);
        }
        return query.getResultList();
    }

    public Candidato buscarPorTipoYNroDocumento(TIPODOCUMENTO tipo, String nroDoc) {
        return em.createQuery("SELECT c FROM Candidato c WHERE c.tipoDocumento = :tipo AND c.nroDocumento = :nro",
                        Candidato.class)
                .setParameter("tipo", tipo)
                .setParameter("nro", nroDoc)
                .getResultStream()
                .findFirst()
                .orElse(null);
    }
}
