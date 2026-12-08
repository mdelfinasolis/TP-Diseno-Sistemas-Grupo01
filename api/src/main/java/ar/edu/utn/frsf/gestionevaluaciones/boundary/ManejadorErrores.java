package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import ar.edu.utn.frsf.gestionevaluaciones.dto.salida.MensajeSalidaDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;

/**
 * Traduce las excepciones a respuestas JSON con el mismo formato que los mensajes de los gestores
 * ({@link MensajeSalidaDTO}), para que el frontend siempre pueda mostrar un mensaje al usuario.
 */
@RestControllerAdvice
public class ManejadorErrores {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorErrores.class);

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<MensajeSalidaDTO> datosMalFormados(Exception e) {
        return error(HttpStatus.BAD_REQUEST, "Datos inválidos",
                "Los datos enviados no tienen el formato esperado.");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<MensajeSalidaDTO> archivoDemasiadoGrande(MaxUploadSizeExceededException e) {
        return error(HttpStatus.PAYLOAD_TOO_LARGE, "Archivo demasiado grande",
                "El archivo supera el tamaño máximo permitido.");
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<MensajeSalidaDTO> noEncontrado(RecursoNoEncontradoException e) {
        return error(HttpStatus.NOT_FOUND, "No encontrado", e.getMessage());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<MensajeSalidaDTO> rutaInexistente(NoResourceFoundException e) {
        return error(HttpStatus.NOT_FOUND, "No encontrado", "El servicio solicitado no existe.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<MensajeSalidaDTO> errorInesperado(Exception e) {
        LOG.error("Error inesperado", e);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Error inesperado",
                "Ocurrió un error inesperado. Intente nuevamente.");
    }

    static ResponseEntity<MensajeSalidaDTO> error(HttpStatus estado, String titulo, String descripcion) {
        return ResponseEntity.status(estado)
                .body(new MensajeSalidaDTO(MensajeSalidaDTO.ERROR, titulo, descripcion, List.of(descripcion)));
    }
}
