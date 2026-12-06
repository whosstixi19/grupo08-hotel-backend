package ec.edu.ups.hotel.model.repository;

import ec.edu.ups.hotel.model.Pago;
import org.springframework.data.repository.CrudRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface PagoRepository extends CrudRepository<Pago, Long> {
    List<Pago> findByFacturaId(Long facturaId);
    List<Pago> findByMetodoPago(String metodoPago);
    List<Pago> findByEstadoTransaccion(String estadoTransaccion);
    List<Pago> findByFechaPagoBetween(LocalDateTime inicio, LocalDateTime fin);
}
