package ec.edu.ups.hotel.service;

import ec.edu.ups.hotel.model.Factura;
import ec.edu.ups.hotel.model.Pago;
import ec.edu.ups.hotel.model.repository.FacturaRepository;
import ec.edu.ups.hotel.model.repository.PagoRepository;
import ec.edu.ups.hotel.response.ErrorRest;
import ec.edu.ups.hotel.response.ReportePagosResponse;
import ec.edu.ups.hotel.response.ResponseRest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class PagoServiceImpl implements PagoService {

    private static final Set<String> METODOS_VALIDOS = Set.of("TARJETA", "EFECTIVO", "TRANSFERENCIA");
    private static final Set<String> ESTADOS_VALIDOS = Set.of("APROBADO", "RECHAZADO", "PENDIENTE");
    // Evita guardar números de tarjeta reales (RNF-03 PCI-DSS: solo tokens o referencias)
    private static final Pattern PATRON_TARJETA = Pattern.compile("^\\d{13,19}$");

    private final PagoRepository pagoRepository;
    private final FacturaRepository facturaRepository;

    public PagoServiceImpl(PagoRepository pagoRepository, FacturaRepository facturaRepository) {
        this.pagoRepository = pagoRepository;
        this.facturaRepository = facturaRepository;
    }

    @Override
    public ResponseRest<Pago> consultar() {
        ResponseRest<Pago> response = new ResponseRest<>();
        pagoRepository.findAll().forEach(response.getData()::add);
        return response;
    }

    @Override
    public ResponseRest<Pago> consultarPorId(Long id) {
        ResponseRest<Pago> response = new ResponseRest<>();
        Optional<Pago> pago = pagoRepository.findById(id);
        if (pago.isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "Pago no encontrado con id: " + id, "id"));
            return response;
        }
        response.getData().add(pago.get());
        return response;
    }

    @Override
    public ResponseRest<Pago> consultarPorFactura(Long facturaId) {
        ResponseRest<Pago> response = new ResponseRest<>();
        if (facturaRepository.findById(facturaId).isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "Factura no encontrada con id: " + facturaId, "facturaId"));
            return response;
        }
        response.getData().addAll(pagoRepository.findByFacturaId(facturaId));
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<Pago> registrar(Pago pago) {
        ResponseRest<Pago> response = new ResponseRest<>();

        if (pago == null) {
            response.getErrors().add(new ErrorRest(400, "Los datos del pago son obligatorios", "pago"));
            return response;
        }
        if (pago.getFactura() == null || pago.getFactura().getId() == null) {
            response.getErrors().add(new ErrorRest(400, "Debe indicar el ID de la factura", "factura.id"));
        }
        if (pago.getMonto() == null || pago.getMonto().compareTo(BigDecimal.ZERO) <= 0) {
            response.getErrors().add(new ErrorRest(400, "El monto debe ser mayor a 0", "monto"));
        }

        String metodo = pago.getMetodoPago() == null ? "" : pago.getMetodoPago().trim().toUpperCase();
        if (!METODOS_VALIDOS.contains(metodo)) {
            response.getErrors().add(new ErrorRest(400, "Método de pago inválido. Permitidos: TARJETA, EFECTIVO, TRANSFERENCIA", "metodoPago"));
        }

        String estado = (pago.getEstadoTransaccion() == null || pago.getEstadoTransaccion().isBlank())
                ? "APROBADO"
                : pago.getEstadoTransaccion().trim().toUpperCase();
        if (!ESTADOS_VALIDOS.contains(estado)) {
            response.getErrors().add(new ErrorRest(400, "Estado de transacción inválido. Permitidos: APROBADO, RECHAZADO, PENDIENTE", "estadoTransaccion"));
        }

        String referencia = pago.getReferencia() == null ? "" : pago.getReferencia().trim();
        if (("TARJETA".equals(metodo) || "TRANSFERENCIA".equals(metodo)) && referencia.isBlank()) {
            response.getErrors().add(new ErrorRest(400, "La referencia transaccional es obligatoria para " + metodo, "referencia"));
        }
        if (!referencia.isBlank() && PATRON_TARJETA.matcher(referencia.replaceAll("[\\s-]", "")).matches()) {
            response.getErrors().add(new ErrorRest(400, "Por cumplimiento PCI-DSS (RNF-03) no se permiten números de tarjeta; envíe el token o referencia de la pasarela", "referencia"));
        }

        if (!response.getErrors().isEmpty()) {
            return response;
        }

        Optional<Factura> facturaOpt = facturaRepository.findById(pago.getFactura().getId());
        if (facturaOpt.isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "Factura no encontrada con id: " + pago.getFactura().getId(), "factura.id"));
            return response;
        }

        Factura factura = facturaOpt.get();
        if ("ANULADA".equals(factura.getEstado())) {
            response.getErrors().add(new ErrorRest(409, "No se puede registrar pagos en una factura anulada", "factura.estado"));
            return response;
        }
        if ("PAGADA".equals(factura.getEstado())) {
            response.getErrors().add(new ErrorRest(409, "La factura ya se encuentra pagada en su totalidad", "factura.estado"));
            return response;
        }

        BigDecimal monto = pago.getMonto().setScale(2, RoundingMode.HALF_UP);
        if ("APROBADO".equals(estado)) {
            BigDecimal pagadoPrevio = pagoRepository.findByFacturaId(factura.getId()).stream()
                    .filter(p -> "APROBADO".equals(p.getEstadoTransaccion()))
                    .map(Pago::getMonto)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal saldoPendiente = factura.getTotal().subtract(pagadoPrevio);
            if (monto.compareTo(saldoPendiente) > 0) {
                response.getErrors().add(new ErrorRest(400, "El monto excede el saldo pendiente de la factura (" + saldoPendiente + ")", "monto"));
                return response;
            }
            if (monto.compareTo(saldoPendiente) == 0) {
                factura.setEstado("PAGADA");
                facturaRepository.save(factura);
            }
        }

        pago.setId(null);
        pago.setFactura(factura);
        pago.setMetodoPago(metodo);
        pago.setMonto(monto);
        pago.setReferencia(referencia.isBlank() ? null : referencia);
        pago.setEstadoTransaccion(estado);
        pago.setFechaPago(LocalDateTime.now());

        response.getData().add(pagoRepository.save(pago));
        return response;
    }

    @Override
    public ResponseRest<ReportePagosResponse> generarReporte(LocalDate desde, LocalDate hasta) {
        ResponseRest<ReportePagosResponse> response = new ResponseRest<>();

        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            response.getErrors().add(new ErrorRest(400, "La fecha 'desde' no puede ser posterior a 'hasta'", "desde"));
            return response;
        }

        List<Factura> facturas = new ArrayList<>();
        List<Pago> pagos = new ArrayList<>();

        if (desde == null && hasta == null) {
            facturaRepository.findAll().forEach(facturas::add);
            pagoRepository.findAll().forEach(pagos::add);
        } else {
            LocalDateTime inicio = (desde != null ? desde : LocalDate.of(2000, 1, 1)).atStartOfDay();
            LocalDateTime fin = (hasta != null ? hasta : LocalDate.of(2100, 12, 31)).atTime(LocalTime.MAX);
            facturas.addAll(facturaRepository.findByFechaEmisionBetween(inicio, fin));
            pagos.addAll(pagoRepository.findByFechaPagoBetween(inicio, fin));
        }

        ReportePagosResponse reporte = new ReportePagosResponse();
        reporte.setDesde(desde);
        reporte.setHasta(hasta);
        reporte.setFacturasEmitidas(facturas.stream().filter(f -> "EMITIDA".equals(f.getEstado())).count());
        reporte.setFacturasPagadas(facturas.stream().filter(f -> "PAGADA".equals(f.getEstado())).count());
        reporte.setFacturasAnuladas(facturas.stream().filter(f -> "ANULADA".equals(f.getEstado())).count());

        Map<String, BigDecimal> porMetodo = new LinkedHashMap<>();
        porMetodo.put("TARJETA", BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        porMetodo.put("EFECTIVO", BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        porMetodo.put("TRANSFERENCIA", BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));

        BigDecimal totalIngresos = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        long aprobados = 0;
        long rechazados = 0;

        for (Pago pago : pagos) {
            if ("APROBADO".equals(pago.getEstadoTransaccion())) {
                aprobados++;
                totalIngresos = totalIngresos.add(pago.getMonto());
                porMetodo.merge(pago.getMetodoPago(), pago.getMonto(), BigDecimal::add);
            } else if ("RECHAZADO".equals(pago.getEstadoTransaccion())) {
                rechazados++;
            }
        }

        reporte.setPagosAprobados(aprobados);
        reporte.setPagosRechazados(rechazados);
        reporte.setTotalIngresos(totalIngresos.setScale(2, RoundingMode.HALF_UP));
        reporte.setIngresosPorMetodo(porMetodo);

        response.getData().add(reporte);
        return response;
    }
}
