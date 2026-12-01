package cl.aprendoia.notificaciones.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

@RestControllerAdvice
public class ManejadorErrores {

    public record ErrorApi(int estado, String mensaje, List<String> detalles) {}

    @ExceptionHandler(Errores.NoEncontrado.class)
    public ResponseEntity<ErrorApi> noEncontrado(Errores.NoEncontrado e) {
        return construir(HttpStatus.NOT_FOUND, e.getMessage(), List.of());
    }

    @ExceptionHandler(Errores.Prohibido.class)
    public ResponseEntity<ErrorApi> prohibido(Errores.Prohibido e) {
        return construir(HttpStatus.FORBIDDEN, e.getMessage(), List.of());
    }

    @ExceptionHandler(Errores.NoDisponible.class)
    public ResponseEntity<ErrorApi> noDisponible(Errores.NoDisponible e) {
        return construir(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage(), List.of());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorApi> invalido(IllegalArgumentException e) {
        return construir(HttpStatus.BAD_REQUEST, e.getMessage(), List.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorApi> validacion(MethodArgumentNotValidException e) {
        List<String> detalles = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .toList();
        return construir(HttpStatus.BAD_REQUEST, "Datos inválidos", detalles);
    }

    private ResponseEntity<ErrorApi> construir(HttpStatus estado, String mensaje, List<String> detalles) {
        return ResponseEntity.status(estado).body(new ErrorApi(estado.value(), mensaje, detalles));
    }
}
