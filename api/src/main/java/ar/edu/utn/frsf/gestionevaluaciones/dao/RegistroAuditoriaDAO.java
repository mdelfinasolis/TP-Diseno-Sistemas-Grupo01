package ar.edu.utn.frsf.gestionevaluaciones.dao;

import ar.edu.utn.frsf.gestionevaluaciones.entity.RegistroAuditoria;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class RegistroAuditoriaDAO extends DAOGenerico<RegistroAuditoria, Integer> {

    @Override
    protected Class<RegistroAuditoria> getClaseEntidad() {
        return RegistroAuditoria.class;
    }

    /** Los registros de auditoría no se eliminan. */
    @Override
    protected void marcarEliminado(RegistroAuditoria entidad) {
        throw new UnsupportedOperationException("Los registros de auditoría no se eliminan");
    }

    /** Registros de un tipo de entidad, del más reciente al más antiguo. */
    public List<RegistroAuditoria> buscarPorEntidad(String entidad) {
        return em.createQuery("SELECT r FROM RegistroAuditoria r WHERE r.tipoEntidad = :entidad"
                        + " ORDER BY r.fechaHora DESC", RegistroAuditoria.class)
                .setParameter("entidad", entidad)
                .getResultList();
    }

    /** Registros generados por un usuario, del más reciente al más antiguo. */
    public List<RegistroAuditoria> buscarPorUsuario(String usuario) {
        return em.createQuery("SELECT r FROM RegistroAuditoria r WHERE r.usuarioResponsable = :usuario"
                        + " ORDER BY r.fechaHora DESC", RegistroAuditoria.class)
                .setParameter("usuario", usuario)
                .getResultList();
    }
}
