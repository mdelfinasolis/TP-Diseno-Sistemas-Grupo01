package ar.edu.utn.frsf.gestionevaluaciones.dto.salida;

import java.util.ArrayList;
import java.util.List;

/**
 * Patrón Builder: arma un {@link MensajeSalidaDTO} acumulando TODOS los errores de validación
 * (los CU piden informar todas las omisiones juntas). Si al construir hay errores el mensaje es de
 * tipo ERROR; si no, de tipo EXITO con la descripción indicada.
 */
public class MensajeSalidaBuilder {

    private static final String TITULO_ERROR = "Datos incompletos o inválidos";
    private static final String TITULO_EXITO = "Operación realizada";

    private final List<String> errores = new ArrayList<>();
    private String titulo;
    private String descripcion;
    private String campoConFoco;

    public MensajeSalidaBuilder() {
        // mensaje vacío: sin errores ni descripción
    }

    /** Agrega un error a la lista. */
    public MensajeSalidaBuilder agregarError(String error) {
        if (error != null && !error.isBlank()) {
            errores.add(error);
        }
        return this;
    }

    /** Agrega varios errores a la lista. */
    public MensajeSalidaBuilder agregarErrores(List<String> nuevos) {
        if (nuevos != null) {
            nuevos.forEach(this::agregarError);
        }
        return this;
    }

    /** Agrega el error solo si la condición se cumple. */
    public MensajeSalidaBuilder agregarErrorSi(boolean condicion, String error) {
        return condicion ? agregarError(error) : this;
    }

    /** Título del mensaje (si no se indica, se usa uno según el tipo). */
    public MensajeSalidaBuilder titulo(String titulo) {
        this.titulo = titulo;
        return this;
    }

    /** Descripción que se muestra al usuario. */
    public MensajeSalidaBuilder descripcion(String descripcion) {
        this.descripcion = descripcion;
        return this;
    }

    /** Campo de la pantalla que debe recibir el foco. */
    public MensajeSalidaBuilder campoConFoco(String campo) {
        this.campoConFoco = campo;
        return this;
    }

    /** @return true si ya se agregó algún error */
    public boolean tieneErrores() {
        return !errores.isEmpty();
    }

    /** @return el mensaje armado (ERROR si hay errores, EXITO si no) */
    public MensajeSalidaDTO build() {
        if (tieneErrores()) {
            return new MensajeSalidaDTO(MensajeSalidaDTO.ERROR, titulo != null ? titulo : TITULO_ERROR,
                    descripcion, errores, campoConFoco);
        }
        return new MensajeSalidaDTO(MensajeSalidaDTO.EXITO, titulo != null ? titulo : TITULO_EXITO,
                descripcion, List.of(), campoConFoco);
    }
}
