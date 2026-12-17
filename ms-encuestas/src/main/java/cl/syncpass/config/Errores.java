package cl.syncpass.config;

import java.util.Map;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class Errores {
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<?> error(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("mensaje",e.getReason()==null?"Error":e.getReason()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> datos(MethodArgumentNotValidException e) {
        return ResponseEntity.badRequest().body(Map.of("mensaje","Datos inválidos","campos",e.getBindingResult().getFieldErrors().stream().map(f -> f.getField()).distinct().toList()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<?> conflicto(DataIntegrityViolationException e) {
        return ResponseEntity.status(409).body(Map.of("mensaje","Registro duplicado o datos incompatibles"));
    }
}
