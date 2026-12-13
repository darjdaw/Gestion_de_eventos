package daw2a.gestioneventos.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import daw2a.gestioneventos.dominio.Rol;
import daw2a.gestioneventos.dominio.Usuario;
import daw2a.gestioneventos.repo.UsuarioRepo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Recorre la cadena de seguridad completa (registro, login, roles, logout y CORS). */
@SpringBootTest
@AutoConfigureMockMvc
class SeguridadIntegracionTest {

    private static final String CLAVE = "Clave12345";

    @Autowired private MockMvc mockMvc;
    @Autowired private UsuarioRepo usuarioRepo;
    @Autowired private PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String usuarioUnico() {
        return "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    private String json(Object o) throws Exception {
        return objectMapper.writeValueAsString(o);
    }

    private void registrar(String username) throws Exception {
        mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", username, "password", CLAVE, "nombre", "Test"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("PARTICIPANTE"));
    }

    private String login(String username) throws Exception {
        String cuerpo = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", username, "password", CLAVE))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(cuerpo).get("token").asText();
    }

    private String tokenDeOrganizador() throws Exception {
        String username = usuarioUnico();
        usuarioRepo.save(Usuario.builder().username(username).nombre("Org")
                .password(passwordEncoder.encode(CLAVE)).rol(Rol.ORGANIZADOR).build());
        return login(username);
    }

    @Test
    void sinTokenLasRutasProtegidasDan401() throws Exception {
        mockMvc.perform(get("/api/v1/eventos"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void tokenFalsoDa401() throws Exception {
        mockMvc.perform(get("/api/v1/eventos").header(HttpHeaders.AUTHORIZATION, "Bearer no.es.un.jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginConClaveIncorrectaDa401() throws Exception {
        String username = usuarioUnico();
        registrar(username);

        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", username, "password", "otraClave123"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registroDuplicadoDa409() throws Exception {
        String username = usuarioUnico();
        registrar(username);

        mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", username, "password", CLAVE, "nombre", "Otro"))))
                .andExpect(status().isConflict());
    }

    @Test
    void registroIgnoraUnRolSolicitado() throws Exception {
        mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", usuarioUnico(), "password", CLAVE,
                                "nombre", "Listo", "rol", "ORGANIZADOR"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("PARTICIPANTE"));
    }

    @Test
    void participantePuedeConsultarPeroNoCrear() throws Exception {
        String username = usuarioUnico();
        registrar(username);
        String token = login(username);

        mockMvc.perform(get("/api/v1/eventos").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/organizadores").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("nombre", "No debe crearse"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        mockMvc.perform(delete("/api/v1/eventos/1").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void organizadorPuedeCrear() throws Exception {
        String token = tokenDeOrganizador();

        mockMvc.perform(post("/api/v1/organizadores").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nombre", "Org " + usuarioUnico()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists());
    }

    @Test
    void validacionDevuelve400AunSiendoOrganizador() throws Exception {
        String token = tokenDeOrganizador();

        mockMvc.perform(post("/api/v1/organizadores").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("nombre", " "))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    void meDevuelvePerfilSinExponerLaClave() throws Exception {
        String username = usuarioUnico();
        registrar(username);

        mockMvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + login(username)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void logoutInvalidaElToken() throws Exception {
        String username = usuarioUnico();
        registrar(username);
        String token = login(username);

        mockMvc.perform(post("/auth/logout").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void corsPermiteElOrigenDeAngular() throws Exception {
        mockMvc.perform(options("/api/v1/eventos")
                        .header(HttpHeaders.ORIGIN, "http://localhost:4200")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"));
    }

    @Test
    void corsRechazaOtrosOrigenes() throws Exception {
        mockMvc.perform(options("/api/v1/eventos")
                        .header(HttpHeaders.ORIGIN, "http://sitio-malicioso.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden());
    }
}
