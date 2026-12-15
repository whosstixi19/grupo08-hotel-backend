package ec.edu.ups.hotel;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ec.edu.ups.hotel.model.Reserva;
import ec.edu.ups.hotel.model.repository.ReservaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ReservaIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ReservaRepository reservaRepository;

    @BeforeEach
    void limpiarDatos() {
        reservaRepository.deleteAll();
    }

    @Test
    void flujoCompletoSoftLockAntiOverbookingCheckInYCheckOut() throws Exception {
        LocalDate checkIn = LocalDate.now().plusDays(5);
        LocalDate checkOut = LocalDate.now().plusDays(8);

        // 1. Verificar disponibilidad inicial (RF-05)
        mockMvc.perform(get("/api/v1/reservas/disponibilidad")
                        .param("checkIn", checkIn.toString())
                        .param("checkOut", checkOut.toString())
                        .param("habitacionId", "101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errors", hasSize(0)))
                .andExpect(jsonPath("$.data[0].disponible", is(true)))
                .andExpect(jsonPath("$.data[0].noches", is(3)));

        // 2. Crear Pre-Reserva con Soft Lock de 10 minutos (RF-06)
        String nuevaReservaJson = """
                {
                  "clienteId": 1,
                  "habitacionId": 101,
                  "fechaCheckIn": "%s",
                  "fechaCheckOut": "%s",
                  "montoTotal": 180.00
                }
                """.formatted(checkIn, checkOut);

        MvcResult crearResult = mockMvc.perform(post("/api/v1/reservas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nuevaReservaJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.errors", hasSize(0)))
                .andExpect(jsonPath("$.data[0].estadoComercial", is("PRE_RESERVA")))
                .andExpect(jsonPath("$.data[0].expiracionBloqueo", notNullValue()))
                .andExpect(jsonPath("$.data[0].codigoReserva", containsString("RES-")))
                .andReturn();

        JsonNode reservaNode = objectMapper.readTree(crearResult.getResponse().getContentAsString()).path("data").get(0);
        long reservaId = reservaNode.path("id").asLong();
        String codigoReserva = reservaNode.path("codigoReserva").asText();

        // 3. Bloquea intento de solapamiento sobre la misma habitación (RNF-01 Anti-Overbooking)
        String reservaSolapadaJson = """
                {
                  "clienteId": 2,
                  "habitacionId": 101,
                  "fechaCheckIn": "%s",
                  "fechaCheckOut": "%s",
                  "montoTotal": 120.00
                }
                """.formatted(checkIn.plusDays(1), checkOut.plusDays(1));

        mockMvc.perform(post("/api/v1/reservas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservaSolapadaJson))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].codigo", is(409)))
                .andExpect(jsonPath("$.errors[0].campo", is("habitacionId")));

        // 4. Consulta de disponibilidad reporta la habitación 101 como ocupada
        mockMvc.perform(get("/api/v1/reservas/disponibilidad")
                        .param("checkIn", checkIn.plusDays(1).toString())
                        .param("checkOut", checkOut.toString())
                        .param("habitacionId", "101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].disponible", is(false)))
                .andExpect(jsonPath("$.data[0].habitacionesOcupadasIds", hasItem(101)));

        // 5. Permite reserva consecutiva sin solapamiento (checkIn == checkOut anterior)
        String reservaConsecutivaJson = """
                {
                  "clienteId": 2,
                  "habitacionId": 101,
                  "fechaCheckIn": "%s",
                  "fechaCheckOut": "%s",
                  "montoTotal": 120.00
                }
                """.formatted(checkOut, checkOut.plusDays(2));

        mockMvc.perform(post("/api/v1/reservas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservaConsecutivaJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data[0].estadoComercial", is("PRE_RESERVA")));

        // 6. Confirmar reserva dentro de la ventana del Soft Lock (RF-06)
        mockMvc.perform(patch("/api/v1/reservas/{id}/confirmar", reservaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].estadoComercial", is("CONFIRMADA")));

        // 7. Rechaza Check-In si la habitación está SUCIA (RF-07)
        mockMvc.perform(patch("/api/v1/reservas/{id}/check-in", reservaId)
                        .param("estadoFisicoHabitacion", "SUCIA"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].campo", is("estadoFisicoHabitacion")));

        // 8. Ejecuta Check-In con habitación LIMPIA -> EN_HOSPEDAJE y luego Check-Out -> FINALIZADA (RF-07)
        mockMvc.perform(patch("/api/v1/reservas/{id}/check-in", reservaId)
                        .param("estadoFisicoHabitacion", "LIMPIA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].estadoComercial", is("EN_HOSPEDAJE")));

        mockMvc.perform(patch("/api/v1/reservas/{id}/check-out", reservaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].estadoComercial", is("FINALIZADA")));

        // 9. Consultar por código único
        mockMvc.perform(get("/api/v1/reservas/codigo/{codigo}", codigoReserva))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].estadoComercial", is("FINALIZADA")));
    }

    @Test
    void expiracionDeSoftLockCancelaPreReservaYLiberaHabitacion() throws Exception {
        LocalDate checkIn = LocalDate.now().plusDays(3);
        LocalDate checkOut = LocalDate.now().plusDays(5);

        String preReservaJson = """
                {
                  "clienteId": 10,
                  "habitacionId": 202,
                  "fechaCheckIn": "%s",
                  "fechaCheckOut": "%s",
                  "montoTotal": 95.00
                }
                """.formatted(checkIn, checkOut);

        MvcResult result = mockMvc.perform(post("/api/v1/reservas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(preReservaJson))
                .andExpect(status().isCreated())
                .andReturn();

        long id = objectMapper.readTree(result.getResponse().getContentAsString()).path("data").get(0).path("id").asLong();

        // Simular vencimiento de los 10 minutos del Soft Lock
        Reserva guardada = reservaRepository.findById(id).orElseThrow();
        guardada.setExpiracionBloqueo(LocalDateTime.now().minusMinutes(1));
        reservaRepository.save(guardada);

        // Intentar confirmar tras expirar -> 409 Conflict y estado pasa automáticamente a CANCELADA
        mockMvc.perform(patch("/api/v1/reservas/{id}/confirmar", id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].campo", is("expiracionBloqueo")));

        mockMvc.perform(get("/api/v1/reservas/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].estadoComercial", is("CANCELADA")));

        // Ahora la habitación 202 vuelve a estar libre en esas mismas fechas
        mockMvc.perform(post("/api/v1/reservas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(preReservaJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data[0].estadoComercial", is("PRE_RESERVA")));
    }

    @Test
    void cancelacionAntesDeLlegadaNoShowEHistorialDeCliente() throws Exception {
        // Reserva futura para probar cancelación válida antes de fecha de llegada (RF-08)
        LocalDate futuroIn = LocalDate.now().plusDays(10);
        LocalDate futuroOut = LocalDate.now().plusDays(12);

        String reservaFuturaJson = """
                {
                  "clienteId": 7,
                  "habitacionId": 301,
                  "fechaCheckIn": "%s",
                  "fechaCheckOut": "%s",
                  "montoTotal": 210.00
                }
                """.formatted(futuroIn, futuroOut);

        MvcResult futuraRes = mockMvc.perform(post("/api/v1/reservas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservaFuturaJson))
                .andExpect(status().isCreated())
                .andReturn();
        long idFutura = objectMapper.readTree(futuraRes.getResponse().getContentAsString()).path("data").get(0).path("id").asLong();

        mockMvc.perform(patch("/api/v1/reservas/{id}/confirmar", idFutura))
                .andExpect(status().isOk());

        // No permite marcar No-Show antes de la fecha de llegada (RF-10)
        mockMvc.perform(patch("/api/v1/reservas/{id}/no-show", idFutura))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].campo", is("fechaCheckIn")));

        // Cancelación antes de la llegada libera la habitación (RF-08)
        mockMvc.perform(patch("/api/v1/reservas/{id}/cancelar", idFutura))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].estadoComercial", is("CANCELADA")));

        // Reserva para hoy: permite marcar No-Show (RF-10) y rechaza cancelación tardía de confirmada (RF-08)
        LocalDate hoy = LocalDate.now();
        String reservaHoyJson = """
                {
                  "clienteId": 7,
                  "habitacionId": 302,
                  "fechaCheckIn": "%s",
                  "fechaCheckOut": "%s",
                  "montoTotal": 85.00
                }
                """.formatted(hoy, hoy.plusDays(1));

        MvcResult hoyRes = mockMvc.perform(post("/api/v1/reservas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservaHoyJson))
                .andExpect(status().isCreated())
                .andReturn();
        long idHoy = objectMapper.readTree(hoyRes.getResponse().getContentAsString()).path("data").get(0).path("id").asLong();

        mockMvc.perform(patch("/api/v1/reservas/{id}/confirmar", idHoy))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/reservas/{id}/cancelar", idHoy))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].campo", is("fechaCheckIn")));

        mockMvc.perform(patch("/api/v1/reservas/{id}/no-show", idHoy))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].estadoComercial", is("NO_SHOW")));

        // Historial cronológico del cliente 7 retorna ambas reservas (RF-04)
        mockMvc.perform(get("/api/v1/reservas/cliente/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(2)));
    }

    @Test
    void validacionesDeEntradaYDocumentacionOpenApi() throws Exception {
        // Fechas invertidas -> 400 Bad Request
        LocalDate hoy = LocalDate.now().plusDays(2);
        String fechasInvalidasJson = """
                {
                  "clienteId": 1,
                  "habitacionId": 101,
                  "fechaCheckIn": "%s",
                  "fechaCheckOut": "%s",
                  "montoTotal": 100.00
                }
                """.formatted(hoy, hoy.minusDays(1));

        mockMvc.perform(post("/api/v1/reservas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fechasInvalidasJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].campo", is("fechaCheckOut")));

        // Reserva inexistente -> 404 Not Found
        mockMvc.perform(get("/api/v1/reservas/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].codigo", is(404)));

        // OpenAPI incluye endpoints de reservas
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/reservas']", notNullValue()))
                .andExpect(jsonPath("$.paths['/api/v1/reservas/disponibilidad']", notNullValue()));
    }
}
