package ec.edu.ups.hotel.model.repository;

import ec.edu.ups.hotel.model.Factura;
import org.springframework.data.repository.CrudRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface FacturaRepository extends CrudRepository<Factura, Long> {
    Optional<Factura> findByReservaId(Long reservaId);
    Optional<Factura> findByNumeroComprobante(String numeroComprobante);
    List<Factura> findByEstado(String estado);
    List<Factura> findByFechaEmisionBetween(LocalDateTime inicio, LocalDateTime fin);
}
