package com.sami.alertas.infrastructure.inbound.rest;

import com.sami.alertas.domain.exception.AlertaNoEncontradaException;
import com.sami.alertas.domain.exception.EstadoAlertaInvalidoException;
import com.sami.alertas.domain.exception.MaximoReintentosExcedidoException;
import com.sami.alertas.domain.exception.UmbralInvalidoException;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * Traduce las excepciones del dominio y del formato de entrada a HTTP.
 * 400 para invariantes violadas, 404 para recursos inexistentes, con el campo
 * message que consume el frontend.
 */
@RestControllerAdvice
public class RestExceptionHandler {

    @ExceptionHandler(AlertaNoEncontradaException.class)
    public ResponseEntity<Map<String, String>> alertaNoEncontrada(AlertaNoEncontradaException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", e.getMessage()));
    }

    @ExceptionHandler(UmbralInvalidoException.class)
    public ResponseEntity<Map<String, String>> umbralInvalido(UmbralInvalidoException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", e.getMessage()));
    }

    @ExceptionHandler(MaximoReintentosExcedidoException.class)
    public ResponseEntity<Map<String, String>> maximoReintentos(
            MaximoReintentosExcedidoException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", e.getMessage()));
    }

    @ExceptionHandler(EstadoAlertaInvalidoException.class)
    public ResponseEntity<Map<String, String>> estadoInvalido(EstadoAlertaInvalidoException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", e.getMessage()));
    }

    /** Una invariante del dominio (magnitud, referencia, region) no se cumple. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> datosInvalidos(IllegalArgumentException e) {
        String mensaje = e.getMessage() == null ? "Datos invalidos" : e.getMessage();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", mensaje));
    }

    /** Bean Validation: el formato del cuerpo no es valido. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> cuerpoInvalido(MethodArgumentNotValidException e) {
        String mensaje = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(DefaultMessageSourceResolvable::getDefaultMessage)
                .orElse("Datos invalidos");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", mensaje));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> cuerpoIlegible(HttpMessageNotReadableException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", "El cuerpo de la peticion no es valido"));
    }
}
