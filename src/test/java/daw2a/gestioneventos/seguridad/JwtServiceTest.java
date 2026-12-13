package daw2a.gestioneventos.seguridad;

import daw2a.gestioneventos.dominio.Rol;
import daw2a.gestioneventos.dominio.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRETO = "secreto-de-prueba-con-mas-de-32-caracteres";
    private final Usuario usuario = Usuario.builder()
            .id(1L).username("ana").nombre("Ana").password("hash").rol(Rol.ORGANIZADOR).build();

    @Test
    void tokenGeneradoSeParseaConSujetoYRol() {
        JwtService service = new JwtService(SECRETO, 5);

        Claims claims = service.parsear(service.generar(usuario));

        assertThat(claims.getSubject()).isEqualTo("ana");
        assertThat(claims.get(JwtService.CLAIM_ROL, String.class)).isEqualTo("ORGANIZADOR");
        assertThat(claims.getId()).isNotBlank();
    }

    @Test
    void tokenManipuladoSeRechaza() {
        JwtService service = new JwtService(SECRETO, 5);
        String token = service.generar(usuario);
        int i = token.length() - 10; // un carácter dentro de la firma
        char sustituto = token.charAt(i) == 'A' ? 'B' : 'A';
        String manipulado = token.substring(0, i) + sustituto + token.substring(i + 1);

        assertThatThrownBy(() -> service.parsear(manipulado)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenFirmadoConOtroSecretoSeRechaza() {
        String token = new JwtService("otro-secreto-distinto-de-mas-de-32-caracteres", 5).generar(usuario);

        assertThatThrownBy(() -> new JwtService(SECRETO, 5).parsear(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenCaducadoSeRechaza() {
        JwtService service = new JwtService(SECRETO, -1);

        String token = service.generar(usuario);

        assertThatThrownBy(() -> service.parsear(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void secretoCortoOVacioImpideArrancar() {
        assertThatThrownBy(() -> new JwtService("corto", 5)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new JwtService("", 5)).isInstanceOf(IllegalStateException.class);
    }
}
