package ec.edu.ups.hotel;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ec.edu.ups.hotel.model.repository.ClienteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ClienteIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ClienteRepository clienteRepository;

    @BeforeEach
    void limpiarDatos() {
        clienteRepository.deleteAll();
    }

    @Test
    void flujoCompletoCrudYBusquedaDeClientes() throws Exception {
        // 1. Crear cliente con datos válidos (prueba también normalización de espacios y correo)
        String crearJson = """
                {
                  "tipoDocumento": "cedula",
                  "numeroDocumento": " 0102030405 ",
                  "nombres": "María José",
                  "apellidos": "Pérez Gómez",
                  "email": "Maria.Perez@Correo.com",
                  "telefono": "0991234567",
                  "procedencia": "Cuenca, Ecuador"
                }
                """;

        MvcResult crearResult = mockMvc.perform(post("/api/v1/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(crearJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.errors", hasSize(0)))
                .andExpect(jsonPath("$.data[0].tipoDocumento", is("CEDULA")))
                .andExpect(jsonPath("$.data[0].numeroDocumento", is("0102030405")))
                .andExpect(jsonPath("$.data[0].email", is("maria.perez@correo.com")))
                .andReturn();

        JsonNode clienteNode = objectMapper.readTree(crearResult.getResponse().getContentAsString()).path("data").get(0);
        long clienteId = clienteNode.path("id").asLong();

        // 2. Consultar por ID y por documento
        mockMvc.perform(get("/api/v1/clientes/{id}", clienteId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].nombres", is("María José")));

        mockMvc.perform(get("/api/v1/clientes/documento/{doc}", "0102030405"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id", is((int) clienteId)));

        // 3. Buscar por nombre/apellido con parámetro opcional ?q=
        mockMvc.perform(get("/api/v1/clientes").param("q", "pérez"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].numeroDocumento", is("0102030405")));

        // 4. Actualizar cliente manteniendo el mismo documento y correo
        String actualizarJson = """
                {
                  "tipoDocumento": "CEDULA",
                  "numeroDocumento": "0102030405",
                  "nombres": "María José",
                  "apellidos": "Pérez Gómez",
                  "email": "maria.perez@correo.com",
                  "telefono": "0987654321",
                  "procedencia": "Quito, Ecuador"
                }
                """;

        mockMvc.perform(put("/api/v1/clientes/{id}", clienteId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(actualizarJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errors", hasSize(0)))
                .andExpect(jsonPath("$.data[0].telefono", is("0987654321")))
                .andExpect(jsonPath("$.data[0].procedencia", is("Quito, Ecuador")));

        // 5. Eliminar cliente y verificar 404 posterior
        mockMvc.perform(delete("/api/v1/clientes/{id}", clienteId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id", is((int) clienteId)));

        mockMvc.perform(get("/api/v1/clientes/{id}", clienteId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].codigo", is(404)))
                .andExpect(jsonPath("$.errors[0].campo", is("id")));
    }

    @Test
    void rechazaDocumentoDuplicadoYCorreoDuplicado() throws Exception {
        String clienteBase = """
                {
                  "tipoDocumento": "CEDULA",
                  "numeroDocumento": "0105060708",
                  "nombres": "Carlos",
                  "apellidos": "Andrade",
                  "email": "carlos@hotel.com",
                  "telefono": "0998887776",
                  "procedencia": "Guayaquil, Ecuador"
                }
                """;

        mockMvc.perform(post("/api/v1/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(clienteBase))
                .andExpect(status().isCreated());

        // Mismo número de documento (RF-03) -> 409 Conflict
        String docDuplicado = """
                {
                  "tipoDocumento": "CEDULA",
                  "numeroDocumento": "0105060708",
                  "nombres": "Otro",
                  "apellidos": "Huésped",
                  "email": "otro@hotel.com",
                  "procedencia": "Loja, Ecuador"
                }
                """;

        mockMvc.perform(post("/api/v1/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(docDuplicado))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].codigo", is(409)))
                .andExpect(jsonPath("$.errors[0].campo", is("numeroDocumento")));

        // Mismo correo (case-insensitive) -> 409 Conflict
        String correoDuplicado = """
                {
                  "tipoDocumento": "PASAPORTE",
                  "numeroDocumento": "AB987654",
                  "nombres": "Ana",
                  "apellidos": "Torres",
                  "email": "CARLOS@HOTEL.COM",
                  "procedencia": "Bogotá, Colombia"
                }
                """;

        mockMvc.perform(post("/api/v1/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(correoDuplicado))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].codigo", is(409)))
                .andExpect(jsonPath("$.errors[0].campo", is("email")));
    }

    @Test
    void rechazaDatosInvalidosYExponeDocumentacionOpenApi() throws Exception {
        String clienteInvalido = """
                {
                  "tipoDocumento": "CEDULA",
                  "numeroDocumento": "123",
                  "nombres": "",
                  "apellidos": "Salamea",
                  "email": "correo-mal-formado",
                  "telefono": "abc",
                  "procedencia": ""
                }
                """;

        mockMvc.perform(post("/api/v1/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(clienteInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data", hasSize(0)))
                .andExpect(jsonPath("$.errors", hasSize(greaterThanOrEqualTo(4))))
                .andExpect(jsonPath("$.errors[0].codigo", is(400)));

        // Documento inexistente -> 404
        mockMvc.perform(get("/api/v1/clientes/documento/9999999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].campo", is("numeroDocumento")));

        // Contrato OpenAPI/Swagger incluye el módulo de clientes
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/v1/clientes")));
    }
}
