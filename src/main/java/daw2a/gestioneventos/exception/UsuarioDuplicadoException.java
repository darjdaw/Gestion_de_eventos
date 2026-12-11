package daw2a.gestioneventos.exception;

public class UsuarioDuplicadoException extends RuntimeException {
    public UsuarioDuplicadoException(String username) {
        super("Ya existe un usuario con username=" + username);
    }
}
