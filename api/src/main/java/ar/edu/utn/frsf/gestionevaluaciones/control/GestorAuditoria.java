package ar.edu.utn.frsf.gestionevaluaciones.control;

import ar.edu.utn.frsf.gestionevaluaciones.dao.RegistroAuditoriaDAO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.ACCIONAUDITORIA;
import ar.edu.utn.frsf.gestionevaluaciones.entity.RegistroAuditoria;
import ar.edu.utn.frsf.gestionevaluaciones.interfaces.IAuditable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Patrón Facade: único punto de entrada para registrar la auditoría. Los gestores solo indican el
 * usuario, la acción y la entidad; esta fachada obtiene los datos de la entidad, arma el registro
 * con la fecha y hora y lo persiste.
 */
@Service
public class GestorAuditoria {

    private final RegistroAuditoriaDAO registroAuditoriaDAO;
    private final Clock reloj;

    public GestorAuditoria(RegistroAuditoriaDAO registroAuditoriaDAO, Clock reloj) {
        this.registroAuditoriaDAO = registroAuditoriaDAO;
        this.reloj = reloj;
    }

    /**
     * Registra que el usuario realizó la acción sobre la entidad. Forma parte de la transacción
     * de la operación auditada: si la operación falla, el registro no queda.
     *
     * @param usuario   usuario responsable (consultor de la sesión)
     * @param accion    alta, modificación o baja
     * @param auditable entidad afectada
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(String usuario, ACCIONAUDITORIA accion, IAuditable auditable) {
        registroAuditoriaDAO.guardar(crearRegistro(usuario, accion, auditable));
    }

    private RegistroAuditoria crearRegistro(String usuario, ACCIONAUDITORIA accion, IAuditable auditable) {
        return new RegistroAuditoria(usuario, LocalDateTime.now(reloj), accion, auditable.obtenerTipoEntidad(),
                auditable.obtenerIdentificador());
    }
}
