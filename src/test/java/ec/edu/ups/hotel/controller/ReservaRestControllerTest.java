package ec.edu.ups.hotel.controller;

import ec.edu.ups.hotel.model.Reserva;
import ec.edu.ups.hotel.response.DisponibilidadReservaResponse;
import ec.edu.ups.hotel.response.ErrorRest;
import ec.edu.ups.hotel.response.ResponseRest;
import ec.edu.ups.hotel.service.ReservaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservaRestControllerTest {

    @Mock
    private ReservaService reservaService;

    @InjectMocks
    private ReservaRestController reservaController;

    private Reserva reserva;

    @BeforeEach
    void setUp() {
        reserva = new Reserva();
        reserva.setId(1L);
        reserva.setCodigoReserva("RES-2026-A1B2C3D4");
        reserva.setClienteId(1L);
        reserva.setHabitacionId(101L);
        reserva.setFechaCheckIn(LocalDate.now().plusDays(3));
        reserva.setFechaCheckOut(LocalDate.now().plusDays(5));
        reserva.setFechaCreacion(LocalDateTime.now());
        reserva.setEstadoComercial("PRE_RESERVA");
        reserva.setMontoTotal(new BigDecimal("160.00"));
    }

    private ResponseRest<Reserva> respuestaExitosa(Reserva... items) {
        ResponseRest<Reserva> res = new ResponseRest<>();
        res.getData().addAll(List.of(items));
        return res;
    }

    private ResponseRest<Reserva> respuestaError(int codigo, String campo) {
        ResponseRest<Reserva> res = new ResponseRest<>();
        res.getErrors().add(new ErrorRest(codigo, "Error de validación", campo));
        return res;
    }

    @Test
    void consultar_retorna200Y400SegunFiltroDeEstado() {
        when(reservaService.consultar("CONFIRMADA")).thenReturn(respuestaExitosa(reserva));
        when(reservaService.consultar("INVALIDO")).thenReturn(respuestaError(400, "estado"));

        ResponseEntity<ResponseRest<Reserva>> ok = reservaController.consultar("CONFIRMADA");
        ResponseEntity<ResponseRest<Reserva>> bad = reservaController.consultar("INVALIDO");

        assertThat(ok.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(ok.getBody().getData()).containsExactly(reserva);
        assertThat(bad.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(bad.getBody().getErrors().get(0).getCampo()).isEqualTo("estado");
    }

    @Test
    void consultarDisponibilidad_retorna200Y400SegunFechas() {
        LocalDate in = LocalDate.now().plusDays(2);
        LocalDate out = LocalDate.now().plusDays(4);

        DisponibilidadReservaResponse dto = new DisponibilidadReservaResponse();
        dto.setFechaCheckIn(in);
        dto.setFechaCheckOut(out);
        dto.setHabitacionId(101L);
        dto.setNoches(2L);
        dto.setDisponible(true);

        ResponseRest<DisponibilidadReservaResponse> resOk = new ResponseRest<>();
        resOk.getData().add(dto);

        ResponseRest<DisponibilidadReservaResponse> resErr = new ResponseRest<>();
        resErr.getErrors().add(new ErrorRest(400, "Rango inválido", "checkOut"));

        when(reservaService.consultarDisponibilidad(in, out, 101L)).thenReturn(resOk);
        when(reservaService.consultarDisponibilidad(out, in, 101L)).thenReturn(resErr);

        ResponseEntity<ResponseRest<DisponibilidadReservaResponse>> ok =
                reservaController.consultarDisponibilidad(in, out, 101L);
        ResponseEntity<ResponseRest<DisponibilidadReservaResponse>> bad =
                reservaController.consultarDisponibilidad(out, in, 101L);

        assertThat(ok.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(ok.getBody().getData().get(0).isDisponible()).isTrue();
        assertThat(bad.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(bad.getBody().getErrors().get(0).getCampo()).isEqualTo("checkOut");
    }

    @Test
    void consultarPorIdPorCodigoYPorCliente_retorna200Y404Y400() {
        when(reservaService.consultarPorId(1L)).thenReturn(respuestaExitosa(reserva));
        when(reservaService.consultarPorId(99L)).thenReturn(respuestaError(404, "id"));

        assertThat(reservaController.consultarPorId(1L).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reservaController.consultarPorId(99L).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        when(reservaService.consultarPorCodigo("RES-2026-A1B2C3D4")).thenReturn(respuestaExitosa(reserva));
        when(reservaService.consultarPorCodigo("NO-EXISTE")).thenReturn(respuestaError(404, "codigoReserva"));

        assertThat(reservaController.consultarPorCodigo("RES-2026-A1B2C3D4").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reservaController.consultarPorCodigo("NO-EXISTE").getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        when(reservaService.consultarPorCliente(1L)).thenReturn(respuestaExitosa(reserva));
        when(reservaService.consultarPorCliente(0L)).thenReturn(respuestaError(400, "clienteId"));

        assertThat(reservaController.consultarPorCliente(1L).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reservaController.consultarPorCliente(0L).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void crearPreReserva_retorna201CuandoEsValidaY400O409EnErrores() {
        when(reservaService.crearPreReserva(reserva)).thenReturn(respuestaExitosa(reserva));
        ResponseEntity<ResponseRest<Reserva>> created = reservaController.crear(reserva);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody().getData()).containsExactly(reserva);

        when(reservaService.crearPreReserva(reserva)).thenReturn(respuestaError(400, "fechaCheckOut"));
        assertThat(reservaController.crear(reserva).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        when(reservaService.crearPreReserva(reserva)).thenReturn(respuestaError(409, "habitacionId"));
        assertThat(reservaController.crear(reserva).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void transicionesDeEstado_confirmarCheckInCheckOutCancelarNoShowYExpirar() {
        // Confirmar: 200 y 409
        when(reservaService.confirmar(1L)).thenReturn(respuestaExitosa(reserva));
        when(reservaService.confirmar(2L)).thenReturn(respuestaError(409, "expiracionBloqueo"));
        assertThat(reservaController.confirmar(1L).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reservaController.confirmar(2L).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Check-In: 200 y 409
        when(reservaService.registrarCheckIn(1L, "LIMPIA")).thenReturn(respuestaExitosa(reserva));
        when(reservaService.registrarCheckIn(1L, "SUCIA")).thenReturn(respuestaError(409, "estadoFisicoHabitacion"));
        assertThat(reservaController.checkIn(1L, "LIMPIA").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reservaController.checkIn(1L, "SUCIA").getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Check-Out: 200 y 409
        when(reservaService.registrarCheckOut(1L)).thenReturn(respuestaExitosa(reserva));
        when(reservaService.registrarCheckOut(2L)).thenReturn(respuestaError(409, "estadoComercial"));
        assertThat(reservaController.checkOut(1L).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reservaController.checkOut(2L).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Cancelar: 200, 404 y 409
        when(reservaService.cancelar(1L)).thenReturn(respuestaExitosa(reserva));
        when(reservaService.cancelar(99L)).thenReturn(respuestaError(404, "id"));
        when(reservaService.cancelar(2L)).thenReturn(respuestaError(409, "fechaCheckIn"));
        assertThat(reservaController.cancelar(1L).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reservaController.cancelar(99L).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(reservaController.cancelar(2L).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // No-Show: 200 y 409
        when(reservaService.marcarNoShow(1L)).thenReturn(respuestaExitosa(reserva));
        when(reservaService.marcarNoShow(2L)).thenReturn(respuestaError(409, "fechaCheckIn"));
        assertThat(reservaController.marcarNoShow(1L).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(reservaController.marcarNoShow(2L).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Expirar bloqueos: 200
        when(reservaService.liberarBloqueosExpirados()).thenReturn(respuestaExitosa(reserva));
        ResponseEntity<ResponseRest<Reserva>> expiradas = reservaController.liberarBloqueosExpirados();
        assertThat(expiradas.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(reservaService, times(1)).liberarBloqueosExpirados();
    }
}
