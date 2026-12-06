package com.sami.familia.infrastructure.inbound.rest;

import com.sami.familia.domain.exception.EstadoSosInvalidoException;
import com.sami.familia.domain.exception.FamiliaNoEncontradaException;
import com.sami.familia.domain.exception.MaximoMiembrosExcedidoException;
import com.sami.familia.domain.exception.SosNoEncontradoException;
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

    @ExceptionHandler(FamiliaNoEncontradaException.class)
    public ResponseEntity<Map<String, String>> familiaNoEncontrada(FamiliaNoEncontradaException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", e.getMessage()));
    }

    @ExceptionHandler(SosNoEncontradoException.class)
    public ResponseEntity<Map<String, String>> sosNoEncontrado(SosNoEncontradoException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", e.getMessage()));
    }

    @ExceptionHandler(MaximoMiembrosExcedidoException.class)
    public ResponseEntity<Map<String, String>> maximoMiembros(MaximoMiembrosExcedidoException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", e.getMessage()));
    }

    @ExceptionHandler(EstadoSosInvalidoException.class)
    public ResponseEntity<Map<String, String>> estadoInvalido(EstadoSosInvalidoException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", e.getMessage()));
    }

    /** Una invariante del dominio (coordenada, email, nombre) no se cumple. */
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
