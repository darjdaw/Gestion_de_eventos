package daw2a.gestioneventos.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AuthResponseDTO {
    private final String token;
    private final String tipo;
    private final long expiraEnSegundos;
    private final UsuarioResponseDTO usuario;
}
