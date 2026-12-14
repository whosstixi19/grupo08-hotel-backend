package ec.edu.ups.hotel;

import com.fasterxml.jackson.databind.ObjectMapper;
import ec.edu.ups.hotel.model.repository.HabitacionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// @SpringBootTest: levanta la aplicación completa para la prueba
// @AutoConfigureMockMvc: permite "simular" peticiones HTTP sin abrir el navegador
@SpringBootTest
@AutoConfigureMockMvc
class HabitacionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private HabitacionRepository habitacionRepository;

    private static final String HABITACION_VALIDA = """
            {
              "numero": "101",
              "tipo": "doble",
              "capacidad": 2,
              "precioPorNoche": 50.00,
              "descripcion": "Vista al jardín"
            }
            """;

    // Antes de cada prueba se vacía la tabla, para que una prueba no afecte a otra
    @BeforeEach
    void limpiarDatos() {
        habitacionRepository.deleteAll();
    }

    @Test
    void flujoCompletoDeHabitacion() throws Exception {
        // 1. Crear: 201, tipo en mayúsculas y estado LIMPIA por defecto
        MvcResult crear = mockMvc.perform(post("/api/v1/habitaciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(HABITACION_VALIDA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.errors", hasSize(0)))
                .andExpect(jsonPath("$.data[0].tipo", is("DOBLE")))
                .andExpect(jsonPath("$.data[0].estadoFisico", is("LIMPIA")))
                .andReturn();

        long id = objectMapper.readTree(crear.getResponse().getContentAsString())
                .path("data").get(0).path("id").asLong();

        // 2. Filtrar por tipo y capacidad (RF-05)
        mockMvc.perform(get("/api/v1/habitaciones").param("tipo", "DOBLE").param("capacidad", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)));

        mockMvc.perform(get("/api/v1/habitaciones").param("tipo", "SUITE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0)));

        // 3. Cambiar estado físico a SUCIA y listar por estado (RF-09)
        mockMvc.perform(patch("/api/v1/habitaciones/{id}/estado", id).param("estadoFisico", "sucia"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].estadoFisico", is("SUCIA")));

        mockMvc.perform(get("/api/v1/habitaciones/estado/{estado}", "SUCIA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)));

        // 4. Eliminar y comprobar que ya no existe (404)
        mockMvc.perform(delete("/api/v1/habitaciones/{id}", id))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/habitaciones/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].campo", is("id")));
    }

    @Test
    void rechazaNumeroDuplicado() throws Exception {
        mockMvc.perform(post("/api/v1/habitaciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(HABITACION_VALIDA))
                .andExpect(status().isCreated());

        // El mismo número otra vez: 409 Conflict
        mockMvc.perform(post("/api/v1/habitaciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(HABITACION_VALIDA))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].campo", is("numero")));
    }

    @Test
    void rechazaDatosInvalidos() throws Exception {
        String invalida = """
                { "numero": "103", "tipo": "CASA", "capacidad": 2, "precioPorNoche": 0 }
                """;

        // Tipo y precio inválidos: 400 con 2 errores
        mockMvc.perform(post("/api/v1/habitaciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalida))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasSize(2)));

        // Estado físico que no existe: 400
        mockMvc.perform(get("/api/v1/habitaciones/estado/{estado}", "ROTA"))
                .andExpect(status().isBadRequest());
    }
}