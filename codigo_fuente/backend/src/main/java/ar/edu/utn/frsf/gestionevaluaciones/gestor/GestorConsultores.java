package ar.edu.utn.frsf.gestionevaluaciones.gestor;

import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.LoginConsultorEntradaDTO;
import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.SesionConsultorDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.Consultor;
import org.springframework.ldap.core.AttributesMapper;
import org.springframework.ldap.core.LdapTemplate;
import org.springframework.stereotype.Service;

import javax.naming.NamingException;
import javax.naming.directory.Attribute;
import java.util.List;

import static org.springframework.ldap.query.LdapQueryBuilder.query;

/**
 * Gestor de la entidad Consultor (CU001). El consultor no tiene tabla ni DAO: se valida contra el LDAP
 * de la organización, que es también de donde salen su nombre y apellido.
 */
@Service
public class GestorConsultores {

    /** Longitudes máximas definidas por el LDAP (CU001, requerimientos especiales). */
    static final int LONGITUD_USUARIO = 15;
    static final int LONGITUD_CONTRASENA = 20;

    private final LdapTemplate ldapTemplate;

    public GestorConsultores(LdapTemplate ldapTemplate) {
        this.ldapTemplate = ldapTemplate;
    }

    /** Pasos 4 a 6: valida usuario y contraseña en el LDAP y arma la sesión del consultor con sus datos. */
    public SesionConsultorDTO autenticarConsultor(LoginConsultorEntradaDTO datos) {
        if (!validarLDAP(datos)) {
            return SesionConsultorDTO.invalida();
        }
        Consultor consultor = obtenerConsultor(datos.getUsuario());
        return consultor == null ? SesionConsultorDTO.invalida() : crearSesionConsultorDTO(consultor);
    }

    /** Autenticación (bind) contra el LDAP con el usuario y la contraseña ingresados. */
    public boolean validarLDAP(LoginConsultorEntradaDTO datos) {
        String usuario = datos.getUsuario();
        String contrasena = datos.getContrasena();
        if (usuario == null || usuario.isBlank() || contrasena == null || contrasena.isEmpty()
                || usuario.length() > LONGITUD_USUARIO || contrasena.length() > LONGITUD_CONTRASENA) {
            return false;
        }
        try {
            ldapTemplate.authenticate(query().where("uid").is(usuario), contrasena);
            return true;
        } catch (RuntimeException e) {
            // Usuario inexistente, contraseña incorrecta o LDAP no disponible: no se informa el detalle
            return false;
        }
    }

    /** Arma el Consultor con los atributos del LDAP (uid, givenName, sn). */
    public Consultor obtenerConsultor(String usuario) {
        List<Consultor> consultores = ldapTemplate.search(
                query().where("uid").is(usuario),
                (AttributesMapper<Consultor>) attrs -> new Consultor(
                        valor(attrs.get("uid")).toUpperCase(), valor(attrs.get("givenName")), valor(attrs.get("sn"))));
        return consultores.isEmpty() ? null : consultores.get(0);
    }

    public SesionConsultorDTO crearSesionConsultorDTO(Consultor consultor) {
        return new SesionConsultorDTO(consultor.getNombreUsuario(), consultor.getNombre(), consultor.getApellido(), true);
    }

    private static String valor(Attribute atributo) throws NamingException {
        return atributo == null ? "" : String.valueOf(atributo.get());
    }
}
