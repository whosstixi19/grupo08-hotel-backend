package ec.edu.ups.hotel.model.repository;

import ec.edu.ups.hotel.model.Habitacion;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

public interface HabitacionRepository extends CrudRepository<Habitacion, Long> {

    // Usado para validar que el número de habitación sea único. */
    Optional<Habitacion> findByNumero(String numero);

    // Lista habitaciones por estado físico: LIMPIA, SUCIA o EN_MANTENIMIENTO (RF-09). */
    List<Habitacion> findByEstadoFisico(String estadoFisico);
}