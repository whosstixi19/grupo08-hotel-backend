package ec.edu.ups.hotel.service;

import ec.edu.ups.hotel.model.Pago;
import ec.edu.ups.hotel.response.ReportePagosResponse;
import ec.edu.ups.hotel.response.ResponseRest;

import java.time.LocalDate;

public interface PagoService {
    ResponseRest<Pago> consultar();
    ResponseRest<Pago> consultarPorId(Long id);
    ResponseRest<Pago> consultarPorFactura(Long facturaId);
    ResponseRest<Pago> registrar(Pago pago);
    ResponseRest<ReportePagosResponse> generarReporte(LocalDate desde, LocalDate hasta);
}
