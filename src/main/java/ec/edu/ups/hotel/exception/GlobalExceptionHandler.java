package ec.edu.ups.hotel.exception;

import ec.edu.ups.hotel.response.ErrorRest;
import ec.edu.ups.hotel.response.ResponseRest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ResponseRest<Object>> handleValidation(MethodArgumentNotValidException ex) {
        ResponseRest<Object> response = new ResponseRest<>();
        for (FieldError err : ex.getBindingResult().getFieldErrors()) {
            response.getErrors().add(new ErrorRest(HttpStatus.BAD_REQUEST.value(), err.getDefaultMessage(), err.getField()));
        }
        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ResponseRest<Object>> handleConstraintViolation(ConstraintViolationException ex) {
        ResponseRest<Object> response = new ResponseRest<>();
        ex.getConstraintViolations().forEach(v -> response.getErrors().add(
                new ErrorRest(HttpStatus.BAD_REQUEST.value(), v.getMessage(), v.getPropertyPath().toString())
        ));
        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ResponseRest<Object>> handleUnreadableJson(HttpMessageNotReadableException ex) {
        return buildError(HttpStatus.BAD_REQUEST, "El cuerpo JSON de la petición es inválido o tiene formatos incorrectos", "body");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ResponseRest<Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String campo = ex.getName() != null ? ex.getName() : "parametro";
        return buildError(HttpStatus.BAD_REQUEST, "Tipo de dato inválido para el parámetro '" + campo + "'", campo);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ResponseRest<Object>> handleMissingParam(MissingServletRequestParameterException ex) {
        return buildError(HttpStatus.BAD_REQUEST, "Falta el parámetro obligatorio '" + ex.getParameterName() + "'", ex.getParameterName());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ResponseRest<Object>> handleIllegalArgument(IllegalArgumentException ex) {
        return buildError(HttpStatus.BAD_REQUEST, ex.getMessage(), "request");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ResponseRest<Object>> handleNotFound(NoResourceFoundException ex) {
        return buildError(HttpStatus.NOT_FOUND, "Recurso no encontrado: " + ex.getResourcePath(), "path");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ResponseRest<Object>> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex) {
        return buildError(HttpStatus.METHOD_NOT_ALLOWED, "Método HTTP no soportado: " + ex.getMethod(), "method");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ResponseRest<Object>> handleDataIntegrity(DataIntegrityViolationException ex) {
        return buildError(HttpStatus.CONFLICT, "Conflicto de integridad de datos (clave duplicada o referencia inválida)", "database");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ResponseRest<Object>> handleUnexpected(Exception ex) {
        return buildError(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor", "server");
    }

    private ResponseEntity<ResponseRest<Object>> buildError(HttpStatus status, String mensaje, String campo) {
        ResponseRest<Object> response = new ResponseRest<>();
        response.getErrors().add(new ErrorRest(status.value(), mensaje, campo));
        return ResponseEntity.status(status).body(response);
    }
}
