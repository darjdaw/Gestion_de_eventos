package daw2a.gestioneventos.dto.auth;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

/** Registro público: siempre crea un usuario con rol PARTICIPANTE. */
@Getter @Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@NoArgsConstructor @AllArgsConstructor
public class RegisterRequestDTO {
    @NotBlank(message = "El username es obligatorio")
    @Pattern(regexp = "^[A-Za-z0-9_.-]{3,30}$",
            message = "El username debe tener entre 3 y 30 caracteres (letras, números, '_', '.' o '-')")
    private String username;

    // BCrypt solo usa los primeros 72 bytes
    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
    private String password;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    private String nombre;
}
