package daw2a.gestioneventos.contrato;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.yaml.snakeyaml.Yaml;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@SpringBootTest
@AutoConfigureMockMvc
class ContratoOpenApiTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void registroCorrectoCumpleElContrato() throws Exception {
        var alta = Map.of("username", "contrato_01", "password", "Clave12345", "nombre", "Ana");

        contrastar(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(alta)), "post", "/auth/register", 201);
    }

    @Test
    void consultaSinTokenCumpleElContrato() throws Exception {
        contrastar(get("/auth/me"), "get", "/auth/me", 401);
    }

    private void contrastar(MockHttpServletRequestBuilder peticion, String metodo, String ruta,
                            int estado) throws Exception {
        var respuesta = mockMvc.perform(peticion).andReturn().getResponse();
        assertEquals(estado, respuesta.getStatus());

        var contrato = json.valueToTree((Object) new Yaml().load(
                getClass().getResourceAsStream("/static/api-docs/gestioneventos-v1.yaml")));
        var declarada = contrato.path("paths").path(ruta).path(metodo).path("responses").path("" + estado);
        if (declarada.has("$ref")) {
            declarada = contrato.at(declarada.get("$ref").asText().substring(1));
        }
        var esquema = (ObjectNode) declarada.path("content").path("application/json").path("schema");
        esquema.set("components", contrato.get("components"));

        var errores = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012)
                .getSchema(esquema)
                .validate(json.readTree(respuesta.getContentAsString()));
        assertTrue(errores.isEmpty(), errores.toString());
    }
}
