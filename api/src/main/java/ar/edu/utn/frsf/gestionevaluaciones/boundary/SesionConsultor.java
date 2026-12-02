package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.SesionConsultorDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.util.Optional;

/**
 * Acceso al consultor autenticado en CU001, guardado en la sesión HTTP (cookie de sesión).
 */
public final class SesionConsultor {

    /** Atributo de sesión con el consultor autenticado. */
    public static final String ATRIBUTO = "cu001.consultor";

    private SesionConsultor() {
    }

    /**
     * Consultor autenticado en la sesión del pedido, si lo hay.
     *
     * @param request pedido HTTP
     * @return el consultor, o vacío si no inició sesión
     */
    public static Optional<SesionConsultorDTO> obtener(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object valor = session == null ? null : session.getAttribute(ATRIBUTO);
        return valor instanceof SesionConsultorDTO sesion && sesion.isValido() ? Optional.of(sesion) : Optional.empty();
    }

    /**
     * Identificador del consultor autenticado (para los registros de auditoría).
     *
     * @param request pedido HTTP
     * @return el nombre de usuario LDAP del consultor
     * @throws IllegalStateException si no hay sesión (no ocurre: el interceptor lo impide)
     */
    public static String usuario(HttpServletRequest request) {
        return obtener(request)
                .map(SesionConsultorDTO::getNombreUsuario)
                .orElseThrow(() -> new IllegalStateException("No hay un consultor autenticado"));
    }
}
