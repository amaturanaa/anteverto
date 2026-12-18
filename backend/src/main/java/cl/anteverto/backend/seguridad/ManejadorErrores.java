package cl.anteverto.backend.seguridad;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Respuestas de error seguras: mensajes simples, sin detalles internos
 * (OWASP: no filtrar información en los errores).
 */
@RestControllerAdvice
public class ManejadorErrores {

    private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);

    public record RespuestaError(String error) {
    }

    @ExceptionHandler(UrlInvalidaException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public RespuestaError urlInvalida(UrlInvalidaException e) {
        return new RespuestaError(e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public RespuestaError datosInvalidos(MethodArgumentNotValidException e) {
        String mensaje = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getDefaultMessage())
                .orElse("La solicitud no es válida.");
        return new RespuestaError(mensaje);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public RespuestaError jsonInvalido(HttpMessageNotReadableException e) {
        return new RespuestaError("La solicitud no es un JSON válido.");
    }

    /** Cualquier otro error: 404, 405, etc. con su código; lo inesperado, 500 sin detalles. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<RespuestaError> otro(Exception e) {
        if (e instanceof ErrorResponse respuesta) {
            return ResponseEntity.status(respuesta.getStatusCode())
                    .body(new RespuestaError("La solicitud no es válida."));
        }
        // Solo el tipo de error, nunca la URL ni el mensaje completo
        log.error("Error inesperado: {}", e.getClass().getSimpleName());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new RespuestaError("Ocurrió un error. Intenta más tarde."));
    }
}