package ar.edu.utn.frsf.gestionevaluaciones.controller;

import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

/** Traduce las excepciones de los gestores a respuestas HTTP con un MensajeSalidaDTO. */
@RestControllerAdvice
public class ManejadorErrores {

    /** Datos inválidos (400). */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<MensajeSalidaDTO> datosInvalidos(IllegalArgumentException e) {
        return error(HttpStatus.BAD_REQUEST, "Datos inválidos", e.getMessage());
    }

    /** La operación no es posible en el estado actual (409), p. ej. un candidato ya evaluado por otro consultor. */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<MensajeSalidaDTO> conflicto(IllegalStateException e) {
        return error(HttpStatus.CONFLICT, "Operación no permitida", e.getMessage());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<MensajeSalidaDTO> formatoInvalido(Exception e) {
        return error(HttpStatus.BAD_REQUEST, "Datos inválidos", "Los datos enviados no tienen el formato esperado.");
    }

    static ResponseEntity<MensajeSalidaDTO> error(HttpStatus estado, String titulo, String descripcion) {
        return ResponseEntity.status(estado)
                .body(new MensajeSalidaDTO(MensajeSalidaDTO.ERROR, titulo, descripcion, List.of(descripcion)));
    }
}
