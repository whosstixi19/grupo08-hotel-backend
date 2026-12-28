package ec.edu.ups.hotel.service;

import ec.edu.ups.hotel.model.Factura;
import ec.edu.ups.hotel.model.Pago;
import ec.edu.ups.hotel.model.repository.FacturaRepository;
import ec.edu.ups.hotel.model.repository.PagoRepository;
import ec.edu.ups.hotel.response.ErrorRest;
import ec.edu.ups.hotel.response.ReportePagosResponse;
import ec.edu.ups.hotel.response.ResponseRest;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PagoServiceImplTest {

    @Mock
    private PagoRepository pagoRepository;

    @Mock
    private FacturaRepository facturaRepository;

    @InjectMocks
    private PagoServiceImpl pagoService;

    @Test
    void registrarPagoAprobadoTotal_cambiaFacturaAPagadaYPersiste() {
        Factura factura = crearFactura(1L, "EMITIDA", "115.00");
        Pago entrada = crearPago(1L, "tarjeta", "115.00", "TOK-PASARELA-001", null);

        when(facturaRepository.findById(1L)).thenReturn(Optional.of(factura));
        when(pagoRepository.findByFacturaId(1L)).thenReturn(List.of());
        when(pagoRepository.save(any(Pago.class))).thenAnswer(inv -> {
            Pago p = inv.getArgument(0);
            p.setId(10L);
            return p;
        });

        ResponseRest<Pago> res = pagoService.registrar(entrada);

        assertThat(res.getErrors()).isEmpty();
        assertThat(res.getData()).hasSize(1);
        Pago guardado = res.getData().get(0);
        assertThat(guardado.getId()).isEqualTo(10L);
        assertThat(guardado.getMetodoPago()).isEqualTo("TARJETA");
        assertThat(guardado.getEstadoTransaccion()).isEqualTo("APROBADO");
        assertThat(guardado.getMonto()).isEqualByComparingTo("115.00");
        assertThat(guardado.getFechaPago()).isNotNull();
        assertThat(factura.getEstado()).isEqualTo("PAGADA");
        verify(facturaRepository, times(1)).save(factura);
        verify(pagoRepository, times(1)).save(any(Pago.class));
    }

    @Test
    void registrarPagoParcialEnEfectivo_mantieneFacturaEmitida() {
        Factura factura = crearFactura(1L, "EMITIDA", "115.00");
        Pago entrada = crearPago(1L, "EFECTIVO", "50.00", null, "APROBADO");

        when(facturaRepository.findById(1L)).thenReturn(Optional.of(factura));
        when(pagoRepository.findByFacturaId(1L)).thenReturn(List.of());
        when(pagoRepository.save(any(Pago.class))).thenAnswer(inv -> inv.getArgument(0));

        ResponseRest<Pago> res = pagoService.registrar(entrada);

        assertThat(res.getErrors()).isEmpty();
        assertThat(res.getData()).hasSize(1);
        assertThat(res.getData().get(0).getReferencia()).isNull();
        assertThat(factura.getEstado()).isEqualTo("EMITIDA");
        verify(facturaRepository, never()).save(any());
        verify(pagoRepository, times(1)).save(any(Pago.class));
    }

    @Test
    void registrarPagoQueExcedeSaldoPendiente_retorna400YNoGuarda() {
        Factura factura = crearFactura(1L, "EMITIDA", "115.00");
        Pago pagoPrevio = crearPago(1L, "EFECTIVO", "80.00", null, "APROBADO");
        Pago exceso = crearPago(1L, "TRANSFERENCIA", "40.00", "REF-BANK-01", "APROBADO");

        when(facturaRepository.findById(1L)).thenReturn(Optional.of(factura));
        when(pagoRepository.findByFacturaId(1L)).thenReturn(List.of(pagoPrevio));

        ResponseRest<Pago> res = pagoService.registrar(exceso);

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors()).hasSize(1);
        assertThat(res.getErrors().get(0).getCodigo()).isEqualTo(400);
        assertThat(res.getErrors().get(0).getCampo()).isEqualTo("monto");
        assertThat(res.getErrors().get(0).getMensaje()).contains("35.00");
        verify(pagoRepository, never()).save(any());
        verify(facturaRepository, never()).save(any());
    }

    @Test
    void registrarPagoConNumeroTarjetaReal_bloqueaPorPciDssYNoGuarda() {
        Pago tarjetaCruda = crearPago(1L, "TARJETA", "115.00", "4111-1111-1111-1111", "APROBADO");

        ResponseRest<Pago> res = pagoService.registrar(tarjetaCruda);

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors()).hasSize(1);
        assertThat(res.getErrors().get(0).getCodigo()).isEqualTo(400);
        assertThat(res.getErrors().get(0).getCampo()).isEqualTo("referencia");
        assertThat(res.getErrors().get(0).getMensaje()).contains("PCI-DSS");
        verify(pagoRepository, never()).save(any());
        verify(facturaRepository, never()).findById(any());
    }

    @Test
    void registrarPagoConDatosInvalidos_retornaErrores400YNoGuarda() {
        ResponseRest<Pago> nulo = pagoService.registrar(null);
        assertThat(nulo.getErrors().get(0).getCodigo()).isEqualTo(400);
        assertThat(nulo.getErrors().get(0).getCampo()).isEqualTo("pago");

        Pago invalido = new Pago();
        invalido.setMonto(BigDecimal.ZERO);
        invalido.setMetodoPago("CRIPTOMONEDA");
        invalido.setEstadoTransaccion("DESCONOCIDO");

        ResponseRest<Pago> res = pagoService.registrar(invalido);

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors())
                .extracting(ErrorRest::getCodigo, ErrorRest::getCampo)
                .containsExactlyInAnyOrder(
                        Tuple.tuple(400, "factura.id"),
                        Tuple.tuple(400, "monto"),
                        Tuple.tuple(400, "metodoPago"),
                        Tuple.tuple(400, "estadoTransaccion")
                );

        Pago sinRef = crearPago(1L, "TRANSFERENCIA", "50.00", "   ", "APROBADO");
        ResponseRest<Pago> resSinRef = pagoService.registrar(sinRef);
        assertThat(resSinRef.getErrors()).hasSize(1);
        assertThat(resSinRef.getErrors().get(0).getCampo()).isEqualTo("referencia");

        verify(pagoRepository, never()).save(any());
    }

    @Test
    void registrarPagoEnFacturaInexistenteAnuladaOPagada_retorna404Y409SinGuardar() {
        when(facturaRepository.findById(99L)).thenReturn(Optional.empty());
        when(facturaRepository.findById(2L)).thenReturn(Optional.of(crearFactura(2L, "ANULADA", "100.00")));
        when(facturaRepository.findById(3L)).thenReturn(Optional.of(crearFactura(3L, "PAGADA", "100.00")));

        ResponseRest<Pago> noExiste = pagoService.registrar(crearPago(99L, "EFECTIVO", "10.00", null, "APROBADO"));
        assertThat(noExiste.getErrors().get(0).getCodigo()).isEqualTo(404);
        assertThat(noExiste.getErrors().get(0).getCampo()).isEqualTo("factura.id");

        ResponseRest<Pago> anulada = pagoService.registrar(crearPago(2L, "EFECTIVO", "10.00", null, "APROBADO"));
        assertThat(anulada.getErrors().get(0).getCodigo()).isEqualTo(409);
        assertThat(anulada.getErrors().get(0).getCampo()).isEqualTo("factura.estado");

        ResponseRest<Pago> pagada = pagoService.registrar(crearPago(3L, "EFECTIVO", "10.00", null, "APROBADO"));
        assertThat(pagada.getErrors().get(0).getCodigo()).isEqualTo(409);
        assertThat(pagada.getErrors().get(0).getCampo()).isEqualTo("factura.estado");

        verify(pagoRepository, never()).save(any());
    }

    @Test
    void registrarPagoRechazado_persisteTransaccionPeroNoMarcaFacturaComoPagada() {
        Factura factura = crearFactura(1L, "EMITIDA", "115.00");
        Pago rechazado = crearPago(1L, "TARJETA", "115.00", "TOK-FAIL-999", "RECHAZADO");

        when(facturaRepository.findById(1L)).thenReturn(Optional.of(factura));
        when(pagoRepository.save(any(Pago.class))).thenAnswer(inv -> inv.getArgument(0));

        ResponseRest<Pago> res = pagoService.registrar(rechazado);

        assertThat(res.getErrors()).isEmpty();
        assertThat(res.getData()).hasSize(1);
        assertThat(res.getData().get(0).getEstadoTransaccion()).isEqualTo("RECHAZADO");
        assertThat(factura.getEstado()).isEqualTo("EMITIDA");
        verify(facturaRepository, never()).save(any());
        verify(pagoRepository, times(1)).save(any(Pago.class));
    }

    @Test
    void consultarPagosYPorIdYPorFactura_retornaDatosYErrores404() {
        Factura factura = crearFactura(1L, "EMITIDA", "115.00");
        Pago p1 = crearPago(1L, "EFECTIVO", "50.00", null, "APROBADO");
        p1.setId(5L);

        when(pagoRepository.findAll()).thenReturn(List.of(p1));
        when(pagoRepository.findById(5L)).thenReturn(Optional.of(p1));
        when(pagoRepository.findById(99L)).thenReturn(Optional.empty());
        when(facturaRepository.findById(1L)).thenReturn(Optional.of(factura));
        when(facturaRepository.findById(99L)).thenReturn(Optional.empty());
        when(pagoRepository.findByFacturaId(1L)).thenReturn(List.of(p1));

        assertThat(pagoService.consultar().getData()).containsExactly(p1);
        assertThat(pagoService.consultarPorId(5L).getData()).containsExactly(p1);
        assertThat(pagoService.consultarPorId(99L).getErrors().get(0).getCodigo()).isEqualTo(404);
        assertThat(pagoService.consultarPorFactura(1L).getData()).containsExactly(p1);
        assertThat(pagoService.consultarPorFactura(99L).getErrors().get(0).getCodigo()).isEqualTo(404);
    }

    @Test
    void generarReporteSinFechasYConRangoValido_calculaTotalesYAgrupaPorMetodo() {
        List<Factura> facturas = List.of(
                crearFactura(1L, "EMITIDA", "100.00"),
                crearFactura(2L, "PAGADA", "115.00"),
                crearFactura(3L, "ANULADA", "50.00")
        );
        List<Pago> pagos = List.of(
                crearPago(2L, "TARJETA", "100.00", "TOK-1", "APROBADO"),
                crearPago(2L, "EFECTIVO", "15.00", null, "APROBADO"),
                crearPago(1L, "TRANSFERENCIA", "40.00", "REF-2", "RECHAZADO")
        );

        when(facturaRepository.findAll()).thenReturn(facturas);
        when(pagoRepository.findAll()).thenReturn(pagos);

        ResponseRest<ReportePagosResponse> resGlobal = pagoService.generarReporte(null, null);

        assertThat(resGlobal.getErrors()).isEmpty();
        ReportePagosResponse r = resGlobal.getData().get(0);
        assertThat(r.getFacturasEmitidas()).isEqualTo(1);
        assertThat(r.getFacturasPagadas()).isEqualTo(1);
        assertThat(r.getFacturasAnuladas()).isEqualTo(1);
        assertThat(r.getPagosAprobados()).isEqualTo(2);
        assertThat(r.getPagosRechazados()).isEqualTo(1);
        assertThat(r.getTotalIngresos()).isEqualByComparingTo("115.00");
        assertThat(r.getIngresosPorMetodo().get("TARJETA")).isEqualByComparingTo("100.00");
        assertThat(r.getIngresosPorMetodo().get("EFECTIVO")).isEqualByComparingTo("15.00");
        assertThat(r.getIngresosPorMetodo().get("TRANSFERENCIA")).isEqualByComparingTo("0.00");

        LocalDate desde = LocalDate.of(2026, 12, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 31);
        when(facturaRepository.findByFechaEmisionBetween(any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(facturas);
        when(pagoRepository.findByFechaPagoBetween(any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(pagos);

        ResponseRest<ReportePagosResponse> resRango = pagoService.generarReporte(desde, hasta);
        assertThat(resRango.getErrors()).isEmpty();
        assertThat(resRango.getData().get(0).getDesde()).isEqualTo(desde);
        assertThat(resRango.getData().get(0).getHasta()).isEqualTo(hasta);
        assertThat(resRango.getData().get(0).getTotalIngresos()).isEqualByComparingTo("115.00");
        verify(facturaRepository, times(1)).findByFechaEmisionBetween(any(), any());
        verify(pagoRepository, times(1)).findByFechaPagoBetween(any(), any());
    }

    @Test
    void generarReporteConRangoInvalido_retorna400YSinConsultarRepositorios() {
        ResponseRest<ReportePagosResponse> res = pagoService.generarReporte(
                LocalDate.of(2026, 12, 31),
                LocalDate.of(2026, 12, 1)
        );

        assertThat(res.getData()).isEmpty();
        assertThat(res.getErrors()).hasSize(1);
        assertThat(res.getErrors().get(0).getCodigo()).isEqualTo(400);
        assertThat(res.getErrors().get(0).getCampo()).isEqualTo("desde");
        verify(facturaRepository, never()).findAll();
        verify(pagoRepository, never()).findAll();
    }

    private Factura crearFactura(Long id, String estado, String total) {
        Factura f = new Factura();
        f.setId(id);
        f.setReservaId(id * 10);
        f.setEstado(estado);
        f.setTotal(new BigDecimal(total));
        return f;
    }

    private Pago crearPago(Long facturaId, String metodo, String monto, String referencia, String estado) {
        Factura refFactura = new Factura();
        refFactura.setId(facturaId);
        Pago p = new Pago();
        p.setFactura(refFactura);
        p.setMetodoPago(metodo);
        p.setMonto(new BigDecimal(monto));
        p.setReferencia(referencia);
        p.setEstadoTransaccion(estado);
        return p;
    }
}
