package daw2a.gestioneventos.servicio;

import daw2a.gestioneventos.dominio.Rol;
import daw2a.gestioneventos.dominio.Usuario;
import daw2a.gestioneventos.dto.auth.*;
import daw2a.gestioneventos.exception.UsuarioDuplicadoException;
import daw2a.gestioneventos.repo.UsuarioRepo;
import daw2a.gestioneventos.seguridad.JwtService;
import daw2a.gestioneventos.seguridad.ListaTokensRevocados;
import io.jsonwebtoken.Claims;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthServicio {

    private final UsuarioRepo usuarioRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final ListaTokensRevocados revocados;
    // Hash falso para que login tarde lo mismo si el usuario no existe
    private final String hashFalso;

    public AuthServicio(UsuarioRepo usuarioRepo, PasswordEncoder passwordEncoder,
                        JwtService jwtService, ListaTokensRevocados revocados) {
        this.usuarioRepo = usuarioRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.revocados = revocados;
        this.hashFalso = passwordEncoder.encode("no-es-una-contrasenia-real");
    }

    /** El registro público siempre crea PARTICIPANTE: el rol no se elige desde fuera. */
    public UsuarioResponseDTO registrar(RegisterRequestDTO dto) {
        if (usuarioRepo.existsByUsername(dto.getUsername())) {
            throw new UsuarioDuplicadoException(dto.getUsername());
        }
        Usuario usuario = Usuario.builder()
                .username(dto.getUsername())
                .password(passwordEncoder.encode(dto.getPassword()))
                .nombre(dto.getNombre().trim())
                .rol(Rol.PARTICIPANTE)
                .build();
        try {
            return aDto(usuarioRepo.save(usuario));
        } catch (DataIntegrityViolationException e) { // dos registros simultáneos con el mismo username
            throw new UsuarioDuplicadoException(dto.getUsername());
        }
    }

    public AuthResponseDTO login(LoginRequestDTO dto) {
        Usuario usuario = usuarioRepo.findByUsername(dto.getUsername()).orElse(null);
        String hash = usuario != null ? usuario.getPassword() : hashFalso;
        boolean coincide = passwordEncoder.matches(dto.getPassword(), hash);
        if (usuario == null || !coincide) {
            throw new BadCredentialsException("Credenciales inválidas");
        }
        return new AuthResponseDTO(jwtService.generar(usuario), "Bearer",
                jwtService.duracionEnSegundos(), aDto(usuario));
    }

    public UsuarioResponseDTO perfil(String username) {
        return usuarioRepo.findByUsername(username)
                .map(this::aDto)
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("El usuario ya no existe"));
    }

    /** Invalida el token hasta su caducidad natural. */
    public void logout(String token) {
        Claims claims = jwtService.parsear(token);
        revocados.revocar(claims.getId(), claims.getExpiration().toInstant());
    }

    private UsuarioResponseDTO aDto(Usuario u) {
        return new UsuarioResponseDTO(u.getId(), u.getUsername(), u.getNombre(), u.getRol().name());
    }
}
