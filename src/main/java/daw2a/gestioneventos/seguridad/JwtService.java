package daw2a.gestioneventos.seguridad;

import daw2a.gestioneventos.dominio.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.WeakKeyException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/** Genera y valida tokens JWT firmados con HS256. */
@Service
public class JwtService {

    public static final String CLAIM_ROL = "rol";

    private final SecretKey clave;
    private final Duration duracion;

    public JwtService(@Value("${app.jwt.secret:}") String secreto,
                      @Value("${app.jwt.expiration-minutes:60}") long minutos) {
        try {
            this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        } catch (WeakKeyException | IllegalArgumentException e) {
            throw new IllegalStateException(
                    "app.jwt.secret debe tener al menos 32 caracteres. "
                            + "Defínelo (en producción, con la variable de entorno JWT_SECRET).", e);
        }
        this.duracion = Duration.ofMinutes(minutos);
    }

    public String generar(Usuario usuario) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(usuario.getUsername())
                .claim(CLAIM_ROL, usuario.getRol().name())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(duracion)))
                .signWith(clave)
                .compact();
    }

    /** Valida firma y caducidad. Lanza {@link io.jsonwebtoken.JwtException} si el token no es válido. */
    public Claims parsear(String token) {
        return Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
    }

    public long duracionEnSegundos() {
        return duracion.toSeconds();
    }
}
