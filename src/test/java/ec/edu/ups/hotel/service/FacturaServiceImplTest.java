package ec.edu.ups.hotel.service;

import ec.edu.ups.hotel.model.Factura;
import ec.edu.ups.hotel.model.Pago;
import ec.edu.ups.hotel.model.repository.FacturaRepository;
import ec.edu.ups.hotel.model.repository.PagoRepository;
import ec.edu.ups.hotel.response.ErrorRest;
import ec.edu.ups.hotel.response.ResponseRest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FacturaServiceImplTest {

    @Mock
    private FacturaRepository facturaRepository;

    @Mock
    private PagoRepository pagoRepository;

    private FacturaServiceImpl facturaService;

    @BeforeEach
    void setUp() {
        facturaService = new FacturaServiceImpl(facturaRepository, pagoRepository, new BigDecimal("0.15"));
    }

    @Test
    void emitirFacturaValida_calculaIvaTotalYGeneraComprobante() {
        Factura entrada = new Factura();
        entrada.setReservaId(10L);
        entrada.setNoches(2);
        entrada.setSubtotal(new BigDecimal("100.00"));

        when(facturaRepository.findByReservaId(10L)).thenReturn(Optional.empty());
        when(facturaRepository.save(any(Factura.class))).thenAnswer(inv -> {
            Factura guardada = inv.getArgument(0);
            guardada.setId(1L);
            return guardada;
        });

        ResponseRest<Factura> res = facturaService.emitir(entrada);

        assertThat(res.getErrors()).isEmpty();
        assertThat(res.getData()).hasSize(1);
        Factura emitida = res.getData().get(0);
        assertThat(emitida.getId()).isEqualTo(1L);
        assertThat(emitida.getSubtotal()).isEqualByComparingTo("100.00");
        assertThat(emitida.getIva()).isEqualByComparingTo("15.00");
        assertThat(emitida.getTotal()).isEqualByComparingTo("115.00");
        assertThat(emitida.getEstado()).isEqualTo("EMITIDA");
        assertThat(emitida.getNumeroComprobante()).startsWith("FAC-");
        assertThat(emitida.getDetalle()).isEqualTo("Hospedaje - 2 noche(s)");
        assertThat(emitida.getFechaEmision()).isNotNull();
        verify(facturaRepository, times(1)).save(any(Factura.class));
    }

    @Test
    void emitirFacturaConDatosInvalidos_retornaErrores400YNoGuarda() {
        ResponseRest<Factura> resNula = facturaService.emitir(null);
        assertThat(resNula.getData()).isEmpty();
        assertThat(resNula.getErrors()).hasSize(1);
        assertThat(resNula.getErrors().get(0).getCodigo()).isEqualTo(400);
        assertThat(resNula.getErrors().get(0).getCampo()).isEqualTo("factura");

        Factura invalida = new Factura();
        invalida.setReservaId(0L);
        invalida.setNoches(0);
        invalida.setSubtotal(new BigDecimal("-5.00"));

        ResponseRest<Factura> res = facturaService.emitir(invalida);

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors()).hasSize(3);
        assertThat(res.getErrors())
                .extracting(ErrorRest::getCodigo, ErrorRest::getCampo)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple(400, "reservaId"),
                        org.assertj.core.groups.Tuple.tuple(400, "noches"),
                        org.assertj.core.groups.Tuple.tuple(400, "subtotal")
                );
        verify(facturaRepository, never()).save(any());
    }

    @Test
    void emitirFacturaConReservaDuplicada_retorna409YNoGuarda() {
        Factura entrada = new Factura();
        entrada.setReservaId(10L);
        entrada.setNoches(1);
        entrada.setSubtotal(new BigDecimal("80.00"));

        when(facturaRepository.findByReservaId(10L)).thenReturn(Optional.of(new Factura()));

        ResponseRest<Factura> res = facturaService.emitir(entrada);

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors()).hasSize(1);
        assertThat(res.getErrors().get(0).getCodigo()).isEqualTo(409);
        assertThat(res.getErrors().get(0).getCampo()).isEqualTo("reservaId");
        verify(facturaRepository, never()).save(any());
    }

    @Test
    void emitirFacturaConComprobanteDuplicado_retorna409YNoGuarda() {
        Factura entrada = new Factura();
        entrada.setReservaId(11L);
        entrada.setNoches(2);
        entrada.setSubtotal(new BigDecimal("120.00"));
        entrada.setNumeroComprobante(" fac-2026-0001 ");

        when(facturaRepository.findByReservaId(11L)).thenReturn(Optional.empty());
        when(facturaRepository.findByNumeroComprobante("FAC-2026-0001")).thenReturn(Optional.of(new Factura()));

        ResponseRest<Factura> res = facturaService.emitir(entrada);

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors()).hasSize(1);
        assertThat(res.getErrors().get(0).getCodigo()).isEqualTo(409);
        assertThat(res.getErrors().get(0).getCampo()).isEqualTo("numeroComprobante");
        verify(facturaRepository, never()).save(any());
    }

    @Test
    void consultarFacturas_retornaListadoCompleto() {
        Factura f1 = crearFactura(1L, 10L, "EMITIDA");
        Factura f2 = crearFactura(2L, 11L, "PAGADA");
        when(facturaRepository.findAll()).thenReturn(List.of(f1, f2));

        ResponseRest<Factura> res = facturaService.consultar();

        assertThat(res.getErrors()).isEmpty();
        assertThat(res.getData()).containsExactly(f1, f2);
        verify(facturaRepository, times(1)).findAll();
    }

    @Test
    void consultarPorIdYPorReserva_retornaExitoYError404SiNoExiste() {
        Factura existente = crearFactura(1L, 10L, "EMITIDA");
        when(facturaRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(facturaRepository.findById(99L)).thenReturn(Optional.empty());
        when(facturaRepository.findByReservaId(10L)).thenReturn(Optional.of(existente));
        when(facturaRepository.findByReservaId(99L)).thenReturn(Optional.empty());

        ResponseRest<Factura> okId = facturaService.consultarPorId(1L);
        assertThat(okId.getErrors()).isEmpty();
        assertThat(okId.getData()).containsExactly(existente);

        ResponseRest<Factura> errId = facturaService.consultarPorId(99L);
        assertThat(errId.getData()).isEmpty();
        assertThat(errId.getErrors().get(0).getCodigo()).isEqualTo(404);
        assertThat(errId.getErrors().get(0).getCampo()).isEqualTo("id");

        ResponseRest<Factura> okReserva = facturaService.consultarPorReserva(10L);
        assertThat(okReserva.getErrors()).isEmpty();
        assertThat(okReserva.getData()).containsExactly(existente);

        ResponseRest<Factura> errReserva = facturaService.consultarPorReserva(99L);
        assertThat(errReserva.getData()).isEmpty();
        assertThat(errReserva.getErrors().get(0).getCodigo()).isEqualTo(404);
        assertThat(errReserva.getErrors().get(0).getCampo()).isEqualTo("reservaId");
    }

    @Test
    void anularFacturaEmitidaSinPagosAprobados_cambiaEstadoAAnulada() {
        Factura factura = crearFactura(1L, 10L, "EMITIDA");
        Pago pagoRechazado = new Pago();
        pagoRechazado.setEstadoTransaccion("RECHAZADO");

        when(facturaRepository.findById(1L)).thenReturn(Optional.of(factura));
        when(pagoRepository.findByFacturaId(1L)).thenReturn(List.of(pagoRechazado));
        when(facturaRepository.save(factura)).thenReturn(factura);

        ResponseRest<Factura> res = facturaService.anular(1L);

        assertThat(res.getErrors()).isEmpty();
        assertThat(res.getData()).hasSize(1);
        assertThat(res.getData().get(0).getEstado()).isEqualTo("ANULADA");
        verify(facturaRepository, times(1)).save(factura);
    }

    @Test
    void anularFacturaConPagoAprobado_retorna409YNoGuarda() {
        Factura factura = crearFactura(1L, 10L, "EMITIDA");
        Pago pagoAprobado = new Pago();
        pagoAprobado.setEstadoTransaccion("APROBADO");

        when(facturaRepository.findById(1L)).thenReturn(Optional.of(factura));
        when(pagoRepository.findByFacturaId(1L)).thenReturn(List.of(pagoAprobado));

        ResponseRest<Factura> res = facturaService.anular(1L);

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors()).hasSize(1);
        assertThat(res.getErrors().get(0).getCodigo()).isEqualTo(409);
        assertThat(res.getErrors().get(0).getCampo()).isEqualTo("estado");
        assertThat(factura.getEstado()).isEqualTo("EMITIDA");
        verify(facturaRepository, never()).save(any());
    }

    @Test
    void anularFacturaInexistenteOYaAnulada_retorna404Y409SinGuardar() {
        Factura yaAnulada = crearFactura(2L, 11L, "ANULADA");
        when(facturaRepository.findById(99L)).thenReturn(Optional.empty());
        when(facturaRepository.findById(2L)).thenReturn(Optional.of(yaAnulada));

        ResponseRest<Factura> noExiste = facturaService.anular(99L);
        assertThat(noExiste.getErrors().get(0).getCodigo()).isEqualTo(404);
        assertThat(noExiste.getErrors().get(0).getCampo()).isEqualTo("id");

        ResponseRest<Factura> duplicada = facturaService.anular(2L);
        assertThat(duplicada.getErrors().get(0).getCodigo()).isEqualTo(409);
        assertThat(duplicada.getErrors().get(0).getCampo()).isEqualTo("estado");

        verify(facturaRepository, never()).save(any());
    }

    private Factura crearFactura(Long id, Long reservaId, String estado) {
        Factura f = new Factura();
        f.setId(id);
        f.setReservaId(reservaId);
        f.setNumeroComprobante("FAC-2026-000" + id);
        f.setNoches(2);
        f.setSubtotal(new BigDecimal("100.00"));
        f.setIva(new BigDecimal("15.00"));
        f.setTotal(new BigDecimal("115.00"));
        f.setEstado(estado);
        return f;
    }
}
