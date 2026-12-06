package ec.edu.ups.hotel;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ec.edu.ups.hotel.model.repository.FacturaRepository;
import ec.edu.ups.hotel.model.repository.PagoRepository;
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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

@SpringBootTest
@AutoConfigureMockMvc
class PagoFacturacionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PagoRepository pagoRepository;

    @Autowired
    private FacturaRepository facturaRepository;

    @BeforeEach
    void limpiarDatos() {
        pagoRepository.deleteAll();
        facturaRepository.deleteAll();
    }

    @Test
    void flujoCompletoEmitirFacturaPagarYReportar() throws Exception {
        // 1. Emitir factura con subtotal 100.00 -> IVA 15.00, total 115.00
        String facturaJson = """
                {
                  "reservaId": 10,
                  "noches": 2,
                  "detalle": "Suite Ejecutiva - 2 noches",
                  "subtotal": 100.00
                }
                """;

        MvcResult emitirResult = mockMvc.perform(post("/api/v1/facturas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(facturaJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.errors", hasSize(0)))
                .andExpect(jsonPath("$.data[0].estado", is("EMITIDA")))
                .andReturn();

        JsonNode facturaNode = objectMapper.readTree(emitirResult.getResponse().getContentAsString()).path("data").get(0);
        long facturaId = facturaNode.path("id").asLong();
        assertEquals(0, new BigDecimal("15.00").compareTo(facturaNode.path("iva").decimalValue()));
        assertEquals(0, new BigDecimal("115.00").compareTo(facturaNode.path("total").decimalValue()));

        // 2. Rechaza número de tarjeta real (RNF-03 PCI-DSS)
        String pagoTarjetaCruda = """
                {
                  "factura": { "id": %d },
                  "metodoPago": "TARJETA",
                  "monto": 115.00,
                  "referencia": "4111-1111-1111-1111"
                }
                """.formatted(facturaId);

        mockMvc.perform(post("/api/v1/pagos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pagoTarjetaCruda))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].campo", is("referencia")));

        // 3. Registrar pago válido con token de pasarela -> marca factura como PAGADA
        String pagoValido = """
                {
                  "factura": { "id": %d },
                  "metodoPago": "TARJETA",
                  "monto": 115.00,
                  "referencia": "TOK-PASARELA-001"
                }
                """.formatted(facturaId);

        mockMvc.perform(post("/api/v1/pagos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pagoValido))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.errors", hasSize(0)))
                .andExpect(jsonPath("$.data[0].estadoTransaccion", is("APROBADO")))
                .andExpect(jsonPath("$.data[0].factura.estado", is("PAGADA")));

        // 4. No permite anular factura que ya tiene pago aprobado
        mockMvc.perform(patch("/api/v1/facturas/{id}/anular", facturaId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].codigo", is(409)));

        // 5. Reporte consolidado refleja el ingreso
        MvcResult reporteResult = mockMvc.perform(get("/api/v1/reportes/pagos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].facturasPagadas", is(1)))
                .andExpect(jsonPath("$.data[0].pagosAprobados", is(1)))
                .andReturn();

        JsonNode reporteNode = objectMapper.readTree(reporteResult.getResponse().getContentAsString()).path("data").get(0);
        assertEquals(0, new BigDecimal("115.00").compareTo(reporteNode.path("totalIngresos").decimalValue()));
        assertEquals(0, new BigDecimal("115.00").compareTo(reporteNode.path("ingresosPorMetodo").path("TARJETA").decimalValue()));
    }

    @Test
    void globalExceptionHandlerManejaJsonInvalidoYTipoIncorrecto() throws Exception {
        // JSON mal formado -> 400 con estructura ResponseRest / ErrorRest
        mockMvc.perform(post("/api/v1/pagos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ json invalido"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data", hasSize(0)))
                .andExpect(jsonPath("$.errors[0].codigo", is(400)))
                .andExpect(jsonPath("$.errors[0].campo", is("body")));

        // PathVariable con tipo incorrecto -> 400 con estructura ResponseRest / ErrorRest
        mockMvc.perform(get("/api/v1/facturas/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].codigo", is(400)))
                .andExpect(jsonPath("$.errors[0].campo", is("id")));

        // Rango de fechas inválido en reporte -> 400
        mockMvc.perform(get("/api/v1/reportes/pagos")
                        .param("desde", "2026-12-31")
                        .param("hasta", "2026-12-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].campo", is("desde")));
    }
}
