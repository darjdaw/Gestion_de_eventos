package daw2a.gestioneventos.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class UsuarioResponseDTO {
    private final Long id;
    private final String username;
    private final String nombre;
    private final String rol;
}
