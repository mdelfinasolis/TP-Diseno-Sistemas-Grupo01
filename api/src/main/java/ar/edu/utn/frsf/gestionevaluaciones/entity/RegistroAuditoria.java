package ar.edu.utn.frsf.gestionevaluaciones.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/** Registro de auditoría: qué usuario hizo qué acción sobre qué entidad, y cuándo (CU023). */
@Entity
@Table(name = "registro_auditoria")
public class RegistroAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_registro_auditoria")
    private Integer id;

    @Column(name = "usuario_responsable", nullable = false, length = 50)
    private String usuarioResponsable;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "accion", nullable = false, length = 20)
    private ACCIONAUDITORIA accion;

    @Column(name = "tipo_entidad", nullable = false, length = 50)
    private String tipoEntidad;

    @Column(name = "identificador_entidad", nullable = false, length = 100)
    private String identificadorEntidad;

    protected RegistroAuditoria() {
    }

    public RegistroAuditoria(String usuario, LocalDateTime fechaHora, ACCIONAUDITORIA accion, String tipoEntidad,
                             String identificador) {
        this.usuarioResponsable = usuario;
        this.fechaHora = fechaHora;
        this.accion = accion;
        this.tipoEntidad = tipoEntidad;
        this.identificadorEntidad = identificador;
    }

    public Integer getId() {
        return id;
    }

    public String getUsuarioResponsable() {
        return usuarioResponsable;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public ACCIONAUDITORIA getAccion() {
        return accion;
    }

    public String getTipoEntidad() {
        return tipoEntidad;
    }

    public String getIdentificadorEntidad() {
        return identificadorEntidad;
    }
}
