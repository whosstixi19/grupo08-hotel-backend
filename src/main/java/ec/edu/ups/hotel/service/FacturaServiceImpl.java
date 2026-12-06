package ec.edu.ups.hotel.service;

import ec.edu.ups.hotel.model.Factura;
import ec.edu.ups.hotel.model.repository.FacturaRepository;
import ec.edu.ups.hotel.model.repository.PagoRepository;
import ec.edu.ups.hotel.response.ErrorRest;
import ec.edu.ups.hotel.response.ResponseRest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class FacturaServiceImpl implements FacturaService {

    private final FacturaRepository facturaRepository;
    private final PagoRepository pagoRepository;
    private final BigDecimal porcentajeIva;

    public FacturaServiceImpl(
            FacturaRepository facturaRepository,
            PagoRepository pagoRepository,
            @Value("${hotel.iva.porcentaje:0.15}") BigDecimal porcentajeIva) {
        this.facturaRepository = facturaRepository;
        this.pagoRepository = pagoRepository;
        this.porcentajeIva = porcentajeIva;
    }

    @Override
    public ResponseRest<Factura> consultar() {
        ResponseRest<Factura> response = new ResponseRest<>();
        facturaRepository.findAll().forEach(response.getData()::add);
        return response;
    }

    @Override
    public ResponseRest<Factura> consultarPorId(Long id) {
        ResponseRest<Factura> response = new ResponseRest<>();
        Optional<Factura> factura = facturaRepository.findById(id);
        if (factura.isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "Factura no encontrada con id: " + id, "id"));
            return response;
        }
        response.getData().add(factura.get());
        return response;
    }

    @Override
    public ResponseRest<Factura> consultarPorReserva(Long reservaId) {
        ResponseRest<Factura> response = new ResponseRest<>();
        Optional<Factura> factura = facturaRepository.findByReservaId(reservaId);
        if (factura.isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "No existe factura para la reserva: " + reservaId, "reservaId"));
            return response;
        }
        response.getData().add(factura.get());
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<Factura> emitir(Factura factura) {
        ResponseRest<Factura> response = new ResponseRest<>();

        if (factura == null) {
            response.getErrors().add(new ErrorRest(400, "Los datos de la factura son obligatorios", "factura"));
            return response;
        }
        if (factura.getReservaId() == null || factura.getReservaId() <= 0) {
            response.getErrors().add(new ErrorRest(400, "El ID de reserva debe ser mayor a 0", "reservaId"));
        }
        if (factura.getNoches() == null || factura.getNoches() <= 0) {
            response.getErrors().add(new ErrorRest(400, "La cantidad de noches debe ser mayor a 0", "noches"));
        }
        if (factura.getSubtotal() == null || factura.getSubtotal().compareTo(BigDecimal.ZERO) <= 0) {
            response.getErrors().add(new ErrorRest(400, "El subtotal debe ser mayor a 0", "subtotal"));
        }
        if (!response.getErrors().isEmpty()) {
            return response;
        }

        if (facturaRepository.findByReservaId(factura.getReservaId()).isPresent()) {
            response.getErrors().add(new ErrorRest(409, "Ya existe una factura emitida para la reserva " + factura.getReservaId(), "reservaId"));
            return response;
        }

        String comprobante = factura.getNumeroComprobante();
        if (comprobante == null || comprobante.isBlank()) {
            comprobante = generarNumeroComprobante();
        } else {
            comprobante = comprobante.trim().toUpperCase();
            if (facturaRepository.findByNumeroComprobante(comprobante).isPresent()) {
                response.getErrors().add(new ErrorRest(409, "El número de comprobante ya está registrado: " + comprobante, "numeroComprobante"));
                return response;
            }
        }

        BigDecimal subtotal = factura.getSubtotal().setScale(2, RoundingMode.HALF_UP);
        BigDecimal iva = subtotal.multiply(porcentajeIva).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(iva).setScale(2, RoundingMode.HALF_UP);

        factura.setId(null);
        factura.setNumeroComprobante(comprobante);
        factura.setFechaEmision(LocalDateTime.now());
        factura.setSubtotal(subtotal);
        factura.setIva(iva);
        factura.setTotal(total);
        factura.setEstado("EMITIDA");
        if (factura.getDetalle() == null || factura.getDetalle().isBlank()) {
            factura.setDetalle("Hospedaje - " + factura.getNoches() + " noche(s)");
        }

        response.getData().add(facturaRepository.save(factura));
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<Factura> anular(Long id) {
        ResponseRest<Factura> response = new ResponseRest<>();
        Optional<Factura> opt = facturaRepository.findById(id);
        if (opt.isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "Factura no encontrada con id: " + id, "id"));
            return response;
        }

        Factura factura = opt.get();
        if ("ANULADA".equals(factura.getEstado())) {
            response.getErrors().add(new ErrorRest(409, "La factura ya se encuentra anulada", "estado"));
            return response;
        }

        boolean tienePagosAprobados = pagoRepository.findByFacturaId(id).stream()
                .anyMatch(p -> "APROBADO".equals(p.getEstadoTransaccion()));
        if (tienePagosAprobados) {
            response.getErrors().add(new ErrorRest(409, "No se puede anular una factura con pagos aprobados", "estado"));
            return response;
        }

        factura.setEstado("ANULADA");
        response.getData().add(facturaRepository.save(factura));
        return response;
    }

    private String generarNumeroComprobante() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return "FAC-" + LocalDateTime.now().getYear() + "-" + sufijo;
    }
}
