package ec.edu.ups.hotel.service;

import ec.edu.ups.hotel.model.Factura;
import ec.edu.ups.hotel.response.ResponseRest;

public interface FacturaService {
    ResponseRest<Factura> consultar();
    ResponseRest<Factura> consultarPorId(Long id);
    ResponseRest<Factura> consultarPorReserva(Long reservaId);
    ResponseRest<Factura> emitir(Factura factura);
    ResponseRest<Factura> anular(Long id);
}
