package ec.edu.ups.hotel.service;

import ec.edu.ups.hotel.model.Reserva;
import ec.edu.ups.hotel.model.repository.ReservaRepository;
import ec.edu.ups.hotel.response.DisponibilidadReservaResponse;
import ec.edu.ups.hotel.response.ErrorRest;
import ec.edu.ups.hotel.response.ResponseRest;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservaServiceImplTest {

    @Mock
    private ReservaRepository reservaRepository;

    private ReservaServiceImpl reservaService;

    @BeforeEach
    void setUp() {
        reservaService = new ReservaServiceImpl(reservaRepository, 10);
    }

    private Reserva crearReservaBase(Long id, Long clienteId, Long habitacionId, LocalDate checkIn, LocalDate checkOut, String estado) {
        Reserva r = new Reserva();
        r.setId(id);
        r.setCodigoReserva("RES-2026-000" + (id != null ? id : 1));
        r.setClienteId(clienteId);
        r.setHabitacionId(habitacionId);
        r.setFechaCheckIn(checkIn);
        r.setFechaCheckOut(checkOut);
        r.setFechaCreacion(LocalDateTime.now());
        r.setEstadoComercial(estado);
        r.setMontoTotal(new BigDecimal("160.00"));
        if (ReservaServiceImpl.ESTADO_PRE_RESERVA.equals(estado)) {
            r.setExpiracionBloqueo(LocalDateTime.now().plusMinutes(10));
        }
        return r;
    }

    @Test
    void crearPreReservaValida_generaCodigoEstadoPreReservaYBloqueo10Minutos() {
        LocalDate checkIn = LocalDate.now().plusDays(3);
        LocalDate checkOut = LocalDate.now().plusDays(5);

        Reserva entrada = new Reserva();
        entrada.setClienteId(1L);
        entrada.setHabitacionId(101L);
        entrada.setUsuarioId(2L);
        entrada.setFechaCheckIn(checkIn);
        entrada.setFechaCheckOut(checkOut);
        entrada.setMontoTotal(new BigDecimal("150.5"));

        when(reservaRepository.findByEstadoComercialAndExpiracionBloqueoLessThanEqual(eq("PRE_RESERVA"), any()))
                .thenReturn(Collections.emptyList());
        when(reservaRepository.buscarSolapamientosActivosConBloqueo(eq(101L), eq(checkIn), eq(checkOut), any()))
                .thenReturn(Collections.emptyList());
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> {
            Reserva guardada = inv.getArgument(0);
            guardada.setId(1L);
            return guardada;
        });

        ResponseRest<Reserva> res = reservaService.crearPreReserva(entrada);

        assertThat(res.getErrors()).isEmpty();
        assertThat(res.getData()).hasSize(1);
        Reserva creada = res.getData().get(0);
        assertThat(creada.getId()).isEqualTo(1L);
        assertThat(creada.getCodigoReserva()).startsWith("RES-");
        assertThat(creada.getEstadoComercial()).isEqualTo("PRE_RESERVA");
        assertThat(creada.getExpiracionBloqueo()).isAfter(creada.getFechaCreacion());
        assertThat(creada.getMontoTotal()).isEqualByComparingTo("150.50");
        verify(reservaRepository, times(1)).save(any(Reserva.class));
    }

    @Test
    void crearPreReservaConCodigoPersonalizado_normalizaYRechazaDuplicadoOMuyLargo() {
        LocalDate checkIn = LocalDate.now().plusDays(2);
        LocalDate checkOut = LocalDate.now().plusDays(4);

        when(reservaRepository.findByEstadoComercialAndExpiracionBloqueoLessThanEqual(eq("PRE_RESERVA"), any()))
                .thenReturn(Collections.emptyList());

        // Código demasiado largo (> 25 caracteres) -> 400
        Reserva codigoLargo = crearReservaBase(null, 1L, 101L, checkIn, checkOut, null);
        codigoLargo.setCodigoReserva("RES-2026-CODIGO-DEMASIADO-LARGO-999");
        ResponseRest<Reserva> resLargo = reservaService.crearPreReserva(codigoLargo);
        assertThat(resLargo.getErrors()).hasSize(1);
        assertThat(resLargo.getErrors().get(0).getCodigo()).isEqualTo(400);
        assertThat(resLargo.getErrors().get(0).getCampo()).isEqualTo("codigoReserva");

        // Código duplicado -> 409
        Reserva duplicada = crearReservaBase(null, 1L, 101L, checkIn, checkOut, null);
        duplicada.setCodigoReserva(" res-2026-dup ");
        when(reservaRepository.findByCodigoReserva("RES-2026-DUP")).thenReturn(Optional.of(new Reserva()));

        ResponseRest<Reserva> resDup = reservaService.crearPreReserva(duplicada);
        assertThat(resDup.getData()).isEmpty();
        assertThat(resDup.getErrors().get(0).getCodigo()).isEqualTo(409);
        assertThat(resDup.getErrors().get(0).getCampo()).isEqualTo("codigoReserva");
        verify(reservaRepository, never()).save(any());
    }

    @Test
    void crearPreReservaConDatosInvalidos_retornaErrores400YNoGuarda() {
        ResponseRest<Reserva> resNula = reservaService.crearPreReserva(null);
        assertThat(resNula.getErrors()).hasSize(1);
        assertThat(resNula.getErrors().get(0).getCodigo()).isEqualTo(400);
        assertThat(resNula.getErrors().get(0).getCampo()).isEqualTo("reserva");

        Reserva invalida = new Reserva();
        invalida.setClienteId(0L);
        invalida.setHabitacionId(-5L);
        invalida.setUsuarioId(0L);
        invalida.setFechaCheckIn(LocalDate.now().minusDays(1));
        invalida.setFechaCheckOut(LocalDate.now().minusDays(2));
        invalida.setMontoTotal(BigDecimal.ZERO);

        ResponseRest<Reserva> res = reservaService.crearPreReserva(invalida);
        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors())
                .extracting(ErrorRest::getCodigo, ErrorRest::getCampo)
                .containsExactlyInAnyOrder(
                        Tuple.tuple(400, "clienteId"),
                        Tuple.tuple(400, "habitacionId"),
                        Tuple.tuple(400, "usuarioId"),
                        Tuple.tuple(400, "fechaCheckIn"),
                        Tuple.tuple(400, "fechaCheckOut"),
                        Tuple.tuple(400, "montoTotal")
                );

        Reserva sinFechas = new Reserva();
        sinFechas.setClienteId(1L);
        sinFechas.setHabitacionId(101L);
        sinFechas.setMontoTotal(new BigDecimal("80.00"));
        ResponseRest<Reserva> resSinFechas = reservaService.crearPreReserva(sinFechas);
        assertThat(resSinFechas.getErrors())
                .extracting(ErrorRest::getCampo)
                .containsExactlyInAnyOrder("fechaCheckIn", "fechaCheckOut");

        Reserva mismasFechas = crearReservaBase(null, 1L, 101L, LocalDate.now().plusDays(2), LocalDate.now().plusDays(2), null);
        ResponseRest<Reserva> resMismasFechas = reservaService.crearPreReserva(mismasFechas);
        assertThat(resMismasFechas.getData()).isEmpty();
        assertThat(resMismasFechas.getErrors()).hasSize(1);
        assertThat(resMismasFechas.getErrors().get(0).getCodigo()).isEqualTo(400);
        assertThat(resMismasFechas.getErrors().get(0).getCampo()).isEqualTo("fechaCheckOut");

        verify(reservaRepository, never()).save(any());
    }

    @Test
    void crearPreReservaConSolapamientoActivo_bloqueaOverbookingCon409() {
        LocalDate checkIn = LocalDate.now().plusDays(4);
        LocalDate checkOut = LocalDate.now().plusDays(6);
        Reserva entrada = crearReservaBase(null, 2L, 101L, checkIn, checkOut, null);
        entrada.setCodigoReserva(null);

        Reserva existente = crearReservaBase(5L, 1L, 101L, checkIn.minusDays(1), checkOut, "CONFIRMADA");

        when(reservaRepository.findByEstadoComercialAndExpiracionBloqueoLessThanEqual(eq("PRE_RESERVA"), any()))
                .thenReturn(Collections.emptyList());
        when(reservaRepository.buscarSolapamientosActivosConBloqueo(eq(101L), eq(checkIn), eq(checkOut), any()))
                .thenReturn(List.of(existente));

        ResponseRest<Reserva> res = reservaService.crearPreReserva(entrada);

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors()).hasSize(1);
        assertThat(res.getErrors().get(0).getCodigo()).isEqualTo(409);
        assertThat(res.getErrors().get(0).getCampo()).isEqualTo("habitacionId");
        verify(reservaRepository, never()).save(any());
    }

    @Test
    void consultarDisponibilidad_evaluaHabitacionLibreOcupadaConsultaGeneralYErrores400() {
        LocalDate checkIn = LocalDate.now().plusDays(5);
        LocalDate checkOut = LocalDate.now().plusDays(8);

        // Parámetros inválidos -> 400
        ResponseRest<DisponibilidadReservaResponse> errNulos = reservaService.consultarDisponibilidad(null, null, 0L);
        assertThat(errNulos.getErrors())
                .extracting(ErrorRest::getCampo)
                .containsExactlyInAnyOrder("checkIn", "checkOut", "habitacionId");

        ResponseRest<DisponibilidadReservaResponse> errRango = reservaService.consultarDisponibilidad(checkOut, checkIn, 101L);
        assertThat(errRango.getErrors().get(0).getCampo()).isEqualTo("checkOut");

        when(reservaRepository.findByEstadoComercialAndExpiracionBloqueoLessThanEqual(eq("PRE_RESERVA"), any()))
                .thenReturn(Collections.emptyList());
        when(reservaRepository.buscarHabitacionesOcupadasEnRango(eq(checkIn), eq(checkOut), any()))
                .thenReturn(List.of(102L));

        // Habitación 101 libre
        ResponseRest<DisponibilidadReservaResponse> libre = reservaService.consultarDisponibilidad(checkIn, checkOut, 101L);
        assertThat(libre.getErrors()).isEmpty();
        assertThat(libre.getData().get(0).isDisponible()).isTrue();
        assertThat(libre.getData().get(0).getNoches()).isEqualTo(3L);

        // Habitación 102 ocupada
        ResponseRest<DisponibilidadReservaResponse> ocupada = reservaService.consultarDisponibilidad(checkIn, checkOut, 102L);
        assertThat(ocupada.getData().get(0).isDisponible()).isFalse();
        assertThat(ocupada.getData().get(0).getHabitacionesOcupadasIds()).containsExactly(102L);

        // Consulta general (sin habitacionId)
        ResponseRest<DisponibilidadReservaResponse> general = reservaService.consultarDisponibilidad(checkIn, checkOut, null);
        assertThat(general.getData().get(0).isDisponible()).isTrue();
        assertThat(general.getData().get(0).getHabitacionesOcupadasIds()).containsExactly(102L);
    }

    @Test
    void consultarReservas_listaTodasFiltraPorEstadoValidoYRechazaEstadoInvalido() {
        Reserva r1 = crearReservaBase(1L, 1L, 101L, LocalDate.now().plusDays(1), LocalDate.now().plusDays(3), "CONFIRMADA");
        when(reservaRepository.findByEstadoComercialAndExpiracionBloqueoLessThanEqual(eq("PRE_RESERVA"), any()))
                .thenReturn(Collections.emptyList());
        when(reservaRepository.findAll()).thenReturn(List.of(r1));
        when(reservaRepository.findByEstadoComercial("CONFIRMADA")).thenReturn(List.of(r1));

        ResponseRest<Reserva> todas = reservaService.consultar(null);
        assertThat(todas.getErrors()).isEmpty();
        assertThat(todas.getData()).containsExactly(r1);

        ResponseRest<Reserva> filtradas = reservaService.consultar(" confirmada ");
        assertThat(filtradas.getErrors()).isEmpty();
        assertThat(filtradas.getData()).containsExactly(r1);

        ResponseRest<Reserva> invalido = reservaService.consultar("DESCONOCIDO");
        assertThat(invalido.getData()).isEmpty();
        assertThat(invalido.getErrors().get(0).getCodigo()).isEqualTo(400);
        assertThat(invalido.getErrors().get(0).getCampo()).isEqualTo("estado");
    }

    @Test
    void consultarPorIdPorCodigoYPorCliente_manejaExito404YExpiraPreReservaVencida() {
        Reserva expirada = crearReservaBase(1L, 5L, 101L, LocalDate.now().plusDays(2), LocalDate.now().plusDays(4), "PRE_RESERVA");
        expirada.setExpiracionBloqueo(LocalDateTime.now().minusMinutes(2));

        when(reservaRepository.findById(1L)).thenReturn(Optional.of(expirada));
        when(reservaRepository.findById(99L)).thenReturn(Optional.empty());
        when(reservaRepository.save(expirada)).thenReturn(expirada);

        // Al consultar una PRE_RESERVA vencida, pasa automáticamente a CANCELADA
        ResponseRest<Reserva> okId = reservaService.consultarPorId(1L);
        assertThat(okId.getErrors()).isEmpty();
        assertThat(okId.getData().get(0).getEstadoComercial()).isEqualTo("CANCELADA");
        assertThat(okId.getData().get(0).getExpiracionBloqueo()).isNull();

        ResponseRest<Reserva> errId = reservaService.consultarPorId(99L);
        assertThat(errId.getErrors().get(0).getCodigo()).isEqualTo(404);

        // Por código
        ResponseRest<Reserva> errCodigoVacio = reservaService.consultarPorCodigo("  ");
        assertThat(errCodigoVacio.getErrors().get(0).getCodigo()).isEqualTo(400);

        when(reservaRepository.findByCodigoReserva("RES-NO-EXISTE")).thenReturn(Optional.empty());
        ResponseRest<Reserva> errCodigo404 = reservaService.consultarPorCodigo("res-no-existe");
        assertThat(errCodigo404.getErrors().get(0).getCodigo()).isEqualTo(404);

        Reserva confirmada = crearReservaBase(2L, 5L, 102L, LocalDate.now().plusDays(3), LocalDate.now().plusDays(5), "CONFIRMADA");
        when(reservaRepository.findByCodigoReserva("RES-2026-0002")).thenReturn(Optional.of(confirmada));
        ResponseRest<Reserva> okCodigo = reservaService.consultarPorCodigo(" res-2026-0002 ");
        assertThat(okCodigo.getData()).containsExactly(confirmada);

        // Historial por cliente (RF-04)
        ResponseRest<Reserva> errCliente = reservaService.consultarPorCliente(0L);
        assertThat(errCliente.getErrors().get(0).getCodigo()).isEqualTo(400);

        when(reservaRepository.findByEstadoComercialAndExpiracionBloqueoLessThanEqual(eq("PRE_RESERVA"), any()))
                .thenReturn(Collections.emptyList());
        when(reservaRepository.findByClienteIdOrderByFechaCheckInDescFechaCreacionDesc(5L))
                .thenReturn(List.of(confirmada, expirada));

        ResponseRest<Reserva> historial = reservaService.consultarPorCliente(5L);
        assertThat(historial.getErrors()).isEmpty();
        assertThat(historial.getData()).hasSize(2);
    }

    @Test
    void confirmarReserva_confirmaVigenteCancelaSiExpiroSoftLockYValidaEstados() {
        Reserva vigente = crearReservaBase(1L, 1L, 101L, LocalDate.now().plusDays(2), LocalDate.now().plusDays(4), "PRE_RESERVA");
        Reserva vencida = crearReservaBase(2L, 1L, 102L, LocalDate.now().plusDays(2), LocalDate.now().plusDays(4), "PRE_RESERVA");
        vencida.setExpiracionBloqueo(LocalDateTime.now().minusSeconds(10));
        Reserva yaConfirmada = crearReservaBase(3L, 1L, 103L, LocalDate.now().plusDays(2), LocalDate.now().plusDays(4), "CONFIRMADA");

        when(reservaRepository.findById(99L)).thenReturn(Optional.empty());
        when(reservaRepository.findById(1L)).thenReturn(Optional.of(vigente));
        when(reservaRepository.findById(2L)).thenReturn(Optional.of(vencida));
        when(reservaRepository.findById(3L)).thenReturn(Optional.of(yaConfirmada));
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(reservaService.confirmar(99L).getErrors().get(0).getCodigo()).isEqualTo(404);

        ResponseRest<Reserva> ok = reservaService.confirmar(1L);
        assertThat(ok.getErrors()).isEmpty();
        assertThat(ok.getData().get(0).getEstadoComercial()).isEqualTo("CONFIRMADA");
        assertThat(ok.getData().get(0).getExpiracionBloqueo()).isNull();

        ResponseRest<Reserva> exp = reservaService.confirmar(2L);
        assertThat(exp.getErrors().get(0).getCodigo()).isEqualTo(409);
        assertThat(exp.getErrors().get(0).getCampo()).isEqualTo("expiracionBloqueo");
        assertThat(vencida.getEstadoComercial()).isEqualTo("CANCELADA");

        ResponseRest<Reserva> estadoInvalido = reservaService.confirmar(3L);
        assertThat(estadoInvalido.getErrors().get(0).getCodigo()).isEqualTo(409);
        assertThat(estadoInvalido.getErrors().get(0).getCampo()).isEqualTo("estadoComercial");
    }

    @Test
    void registrarCheckInYCheckOut_validaHabitacionLimpiaYTransicionesRF07() {
        Reserva confirmada = crearReservaBase(1L, 1L, 101L, LocalDate.now(), LocalDate.now().plusDays(2), "CONFIRMADA");
        Reserva preReserva = crearReservaBase(2L, 1L, 102L, LocalDate.now(), LocalDate.now().plusDays(2), "PRE_RESERVA");

        when(reservaRepository.findById(99L)).thenReturn(Optional.empty());
        when(reservaRepository.findById(1L)).thenReturn(Optional.of(confirmada));
        when(reservaRepository.findById(2L)).thenReturn(Optional.of(preReserva));
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        // Check-In errores 404 y 409
        assertThat(reservaService.registrarCheckIn(99L, "LIMPIA").getErrors().get(0).getCodigo()).isEqualTo(404);
        assertThat(reservaService.registrarCheckIn(2L, "LIMPIA").getErrors().get(0).getCodigo()).isEqualTo(409);

        ResponseRest<Reserva> habSucia = reservaService.registrarCheckIn(1L, "SUCIA");
        assertThat(habSucia.getErrors().get(0).getCodigo()).isEqualTo(409);
        assertThat(habSucia.getErrors().get(0).getCampo()).isEqualTo("estadoFisicoHabitacion");

        ResponseRest<Reserva> habMantenimiento = reservaService.registrarCheckIn(1L, "EN_MANTENIMIENTO");
        assertThat(habMantenimiento.getErrors().get(0).getCodigo()).isEqualTo(409);
        assertThat(habMantenimiento.getErrors().get(0).getCampo()).isEqualTo("estadoFisicoHabitacion");
        verify(reservaRepository, never()).save(any());

        // Check-In exitoso con habitación LIMPIA -> EN_HOSPEDAJE
        ResponseRest<Reserva> okIn = reservaService.registrarCheckIn(1L, " limpia ");
        assertThat(okIn.getErrors()).isEmpty();
        assertThat(okIn.getData().get(0).getEstadoComercial()).isEqualTo("EN_HOSPEDAJE");

        // Check-Out errores y éxito -> FINALIZADA
        assertThat(reservaService.registrarCheckOut(99L).getErrors().get(0).getCodigo()).isEqualTo(404);
        assertThat(reservaService.registrarCheckOut(2L).getErrors().get(0).getCodigo()).isEqualTo(409);

        ResponseRest<Reserva> okOut = reservaService.registrarCheckOut(1L);
        assertThat(okOut.getErrors()).isEmpty();
        assertThat(okOut.getData().get(0).getEstadoComercial()).isEqualTo("FINALIZADA");
    }

    @Test
    void cancelarReserva_aplicaReglasDePreReservaYFechaDeLlegadaRF08() {
        Reserva preReserva = crearReservaBase(1L, 1L, 101L, LocalDate.now(), LocalDate.now().plusDays(1), "PRE_RESERVA");
        Reserva confirmadaFutura = crearReservaBase(2L, 1L, 102L, LocalDate.now().plusDays(5), LocalDate.now().plusDays(7), "CONFIRMADA");
        Reserva confirmadaHoy = crearReservaBase(3L, 1L, 103L, LocalDate.now(), LocalDate.now().plusDays(2), "CONFIRMADA");
        Reserva yaCancelada = crearReservaBase(4L, 1L, 104L, LocalDate.now().plusDays(3), LocalDate.now().plusDays(4), "CANCELADA");
        Reserva finalizada = crearReservaBase(5L, 1L, 105L, LocalDate.now().minusDays(2), LocalDate.now(), "FINALIZADA");

        when(reservaRepository.findById(99L)).thenReturn(Optional.empty());
        when(reservaRepository.findById(1L)).thenReturn(Optional.of(preReserva));
        when(reservaRepository.findById(2L)).thenReturn(Optional.of(confirmadaFutura));
        when(reservaRepository.findById(3L)).thenReturn(Optional.of(confirmadaHoy));
        when(reservaRepository.findById(4L)).thenReturn(Optional.of(yaCancelada));
        when(reservaRepository.findById(5L)).thenReturn(Optional.of(finalizada));
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(reservaService.cancelar(99L).getErrors().get(0).getCodigo()).isEqualTo(404);
        assertThat(reservaService.cancelar(4L).getErrors().get(0).getCodigo()).isEqualTo(409);
        assertThat(reservaService.cancelar(5L).getErrors().get(0).getCodigo()).isEqualTo(409);

        // PRE_RESERVA se cancela inmediatamente
        ResponseRest<Reserva> okPre = reservaService.cancelar(1L);
        assertThat(okPre.getData().get(0).getEstadoComercial()).isEqualTo("CANCELADA");

        // CONFIRMADA antes de fecha de llegada -> CANCELADA
        ResponseRest<Reserva> okFutura = reservaService.cancelar(2L);
        assertThat(okFutura.getData().get(0).getEstadoComercial()).isEqualTo("CANCELADA");

        // CONFIRMADA en fecha de llegada -> 409 en fechaCheckIn
        ResponseRest<Reserva> errHoy = reservaService.cancelar(3L);
        assertThat(errHoy.getErrors().get(0).getCodigo()).isEqualTo(409);
        assertThat(errHoy.getErrors().get(0).getCampo()).isEqualTo("fechaCheckIn");
    }

    @Test
    void marcarNoShowYLiberarBloqueosExpirados_actualizaEstadosCorrectamente() {
        Reserva confirmadaHoy = crearReservaBase(1L, 1L, 101L, LocalDate.now(), LocalDate.now().plusDays(2), "CONFIRMADA");
        Reserva confirmadaFutura = crearReservaBase(2L, 1L, 102L, LocalDate.now().plusDays(3), LocalDate.now().plusDays(5), "CONFIRMADA");
        Reserva cancelada = crearReservaBase(3L, 1L, 103L, LocalDate.now(), LocalDate.now().plusDays(2), "CANCELADA");

        when(reservaRepository.findById(99L)).thenReturn(Optional.empty());
        when(reservaRepository.findById(1L)).thenReturn(Optional.of(confirmadaHoy));
        when(reservaRepository.findById(2L)).thenReturn(Optional.of(confirmadaFutura));
        when(reservaRepository.findById(3L)).thenReturn(Optional.of(cancelada));
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(reservaService.marcarNoShow(99L).getErrors().get(0).getCodigo()).isEqualTo(404);
        assertThat(reservaService.marcarNoShow(3L).getErrors().get(0).getCodigo()).isEqualTo(409);
        assertThat(reservaService.marcarNoShow(2L).getErrors().get(0).getCampo()).isEqualTo("fechaCheckIn");

        ResponseRest<Reserva> okNoShow = reservaService.marcarNoShow(1L);
        assertThat(okNoShow.getErrors()).isEmpty();
        assertThat(okNoShow.getData().get(0).getEstadoComercial()).isEqualTo("NO_SHOW");

        // Liberación masiva de bloqueos expirados
        Reserva preExpirada = crearReservaBase(10L, 2L, 201L, LocalDate.now().plusDays(1), LocalDate.now().plusDays(2), "PRE_RESERVA");
        preExpirada.setExpiracionBloqueo(LocalDateTime.now().minusMinutes(5));
        when(reservaRepository.findByEstadoComercialAndExpiracionBloqueoLessThanEqual(eq("PRE_RESERVA"), any()))
                .thenReturn(List.of(preExpirada));

        ResponseRest<Reserva> liberadas = reservaService.liberarBloqueosExpirados();
        assertThat(liberadas.getErrors()).isEmpty();
        assertThat(liberadas.getData()).hasSize(1);
        assertThat(liberadas.getData().get(0).getEstadoComercial()).isEqualTo("CANCELADA");
        assertThat(liberadas.getData().get(0).getExpiracionBloqueo()).isNull();
    }
}
