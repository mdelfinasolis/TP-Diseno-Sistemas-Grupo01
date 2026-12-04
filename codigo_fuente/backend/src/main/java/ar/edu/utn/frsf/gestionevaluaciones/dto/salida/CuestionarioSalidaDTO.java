package ar.edu.utn.frsf.gestionevaluaciones.dto.salida;

import ar.edu.utn.frsf.gestionevaluaciones.entity.ESTADOCUESTIONARIO;

import java.io.Serializable;
import java.util.List;

/**
 * Estado del cuestionario que GestorCuestionarios devuelve al frontend en cada paso de CU026
 * (ingreso, inicio y respuesta de un bloque).
 * valido = false cuando no existe la clave, el documento no coincide o el cuestionario no está ACTIVO ni EN_PROCESO.
 * bloqueActual es el primer bloque sin responder (0 si el cuestionario ya terminó).
 * segundosRestantes alimenta la cuenta regresiva (0 si venció el tiempo).
 * mensaje es el texto a mostrar cuando el cuestionario terminó (completo, tiempo máximo, accesos o espera).
 * preguntasSinResponder ("Pregunta N") se informa cuando se envía un bloque incompleto (6.A).
 */
public class CuestionarioSalidaDTO implements Serializable {

    private final String nombreCandidato;
    private final String nombrePuesto;
    private final ESTADOCUESTIONARIO estado;
    private final int bloqueActual;
    private final int cantidadBloques;
    private final int tiempoMaximo;
    private final int segundosRestantes;
    private final boolean valido;
    private final String mensaje;
    private final List<String> preguntasSinResponder;

    public CuestionarioSalidaDTO(String nombreCandidato, String nombrePuesto, ESTADOCUESTIONARIO estado,
                                 int bloqueActual, int cantidadBloques, int tiempoMaximo, int segundosRestantes,
                                 boolean valido, String mensaje, List<String> preguntasSinResponder) {
        this.nombreCandidato = nombreCandidato;
        this.nombrePuesto = nombrePuesto;
        this.estado = estado;
        this.bloqueActual = bloqueActual;
        this.cantidadBloques = cantidadBloques;
        this.tiempoMaximo = tiempoMaximo;
        this.segundosRestantes = segundosRestantes;
        this.valido = valido;
        this.mensaje = mensaje;
        this.preguntasSinResponder = preguntasSinResponder != null ? List.copyOf(preguntasSinResponder) : List.of();
    }

    /** Resultado del ingreso cuando los datos no son válidos (CU001 3.A.2.1). */
    public static CuestionarioSalidaDTO invalido(String mensaje) {
        return new CuestionarioSalidaDTO(null, null, null, 0, 0, 0, 0, false, mensaje, null);
    }

    public String getNombreCandidato() {
        return nombreCandidato;
    }

    public String getNombrePuesto() {
        return nombrePuesto;
    }

    public ESTADOCUESTIONARIO getEstado() {
        return estado;
    }

    public int getBloqueActual() {
        return bloqueActual;
    }

    public int getCantidadBloques() {
        return cantidadBloques;
    }

    public int getTiempoMaximo() {
        return tiempoMaximo;
    }

    public int getSegundosRestantes() {
        return segundosRestantes;
    }

    public boolean isValido() {
        return valido;
    }

    public String getMensaje() {
        return mensaje;
    }

    public List<String> getPreguntasSinResponder() {
        return preguntasSinResponder;
    }
}
