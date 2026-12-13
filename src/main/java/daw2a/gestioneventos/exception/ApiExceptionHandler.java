package daw2a.gestioneventos.exception;

import daw2a.gestioneventos.dto.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.List;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler({EventoNoEncontradoException.class, OrganizadorNotFoundException.class})
    public ResponseEntity<ApiError> handleNoEncontrado(RuntimeException ex, HttpServletRequest request) {
        return respuesta(HttpStatus.NOT_FOUND, ex.getMessage(), request, null);
    }

    @ExceptionHandler({EventoDuplicadoException.class, UsuarioDuplicadoException.class})
    public ResponseEntity<ApiError> handleDuplicado(RuntimeException ex, HttpServletRequest request) {
        return respuesta(HttpStatus.CONFLICT, ex.getMessage(), request, null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidacion(MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<String> errores = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .toList();
        return respuesta(HttpStatus.BAD_REQUEST, "Datos de entrada no válidos", request, errores);
    }

    /** 401: sin token, token inválido/caducado/revocado o credenciales incorrectas. */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiError> handleNoAutenticado(AuthenticationException ex, HttpServletRequest request) {
        String mensaje = ex instanceof BadCredentialsException
                ? "Credenciales inválidas"
                : "Autenticación requerida: falta el token o no es válido";
        return respuesta(HttpStatus.UNAUTHORIZED, mensaje, request, null);
    }

    /** 403: autenticado, pero sin el rol necesario. */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccesoDenegado(AccessDeniedException ex, HttpServletRequest request) {
        return respuesta(HttpStatus.FORBIDDEN, "No tienes permisos para realizar esta acción", request, null);
    }

    private ResponseEntity<ApiError> respuesta(HttpStatus status, String mensaje,
                                               HttpServletRequest request, List<String> errores) {
        ApiError error = new ApiError();
        error.setTimestamp(LocalDateTime.now());
        error.setStatus(status.value());
        error.setError(status.getReasonPhrase());
        error.setMessage(mensaje);
        error.setPath(request.getRequestURI());
        error.setErrors(errores);
        return ResponseEntity.status(status).body(error);
    }
}
