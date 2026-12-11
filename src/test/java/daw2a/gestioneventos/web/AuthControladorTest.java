package daw2a.gestioneventos.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import daw2a.gestioneventos.dto.auth.*;
import daw2a.gestioneventos.exception.UsuarioDuplicadoException;
import daw2a.gestioneventos.seguridad.ConSeguridad;
import daw2a.gestioneventos.servicio.AuthServicio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthControlador.class)
@ConSeguridad
class AuthControladorTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthServicio authServicio;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void loginCorrectoDevuelveToken() throws Exception {
        var usuario = new UsuarioResponseDTO(1L, "ana", "Ana", "PARTICIPANTE");
        when(authServicio.login(any(LoginRequestDTO.class)))
                .thenReturn(new AuthResponseDTO("token.jwt", "Bearer", 3600, usuario));

        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequestDTO("ana", "Clave1234"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token.jwt"))
                .andExpect(jsonPath("$.usuario.rol").value("PARTICIPANTE"));
    }

    @Test
    void loginIncorrectoDevuelve401ConApiError() throws Exception {
        when(authServicio.login(any(LoginRequestDTO.class))).thenThrow(new BadCredentialsException("x"));

        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequestDTO("ana", "mala"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/auth/login"));
    }

    @Test
    void registroValidoDevuelve201() throws Exception {
        when(authServicio.registrar(any(RegisterRequestDTO.class)))
                .thenReturn(new UsuarioResponseDTO(2L, "ana", "Ana", "PARTICIPANTE"));

        mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequestDTO("ana", "Clave1234", "Ana"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("PARTICIPANTE"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void registroInvalidoDevuelve400ConDetalle() throws Exception {
        mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequestDTO("a b", "corta", " "))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    void registroDuplicadoDevuelve409() throws Exception {
        when(authServicio.registrar(any(RegisterRequestDTO.class))).thenThrow(new UsuarioDuplicadoException("ana"));

        mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequestDTO("ana", "Clave1234", "Ana"))))
                .andExpect(status().isConflict());
    }

    @Test
    void meSinTokenDevuelve401() throws Exception {
        mockMvc.perform(get("/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @WithMockUser(username = "ana", roles = "PARTICIPANTE")
    void meAutenticadoDevuelvePerfil() throws Exception {
        when(authServicio.perfil("ana")).thenReturn(new UsuarioResponseDTO(1L, "ana", "Ana", "PARTICIPANTE"));

        mockMvc.perform(get("/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("ana"));
    }
}
