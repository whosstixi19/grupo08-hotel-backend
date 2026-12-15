package ec.edu.ups.hotel.model.repository;

import ec.edu.ups.hotel.model.Reserva;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReservaRepository extends CrudRepository<Reserva, Long> {

    Optional<Reserva> findByCodigoReserva(String codigoReserva);

    List<Reserva> findByClienteIdOrderByFechaCheckInDescFechaCreacionDesc(Long clienteId);

    List<Reserva> findByHabitacionIdOrderByFechaCheckInAsc(Long habitacionId);

    List<Reserva> findByEstadoComercial(String estadoComercial);

    List<Reserva> findByEstadoComercialAndExpiracionBloqueoLessThanEqual(String estadoComercial, LocalDateTime referencia);

    List<Reserva> findByEstadoComercialAndFechaCheckInLessThan(String estadoComercial, LocalDate fechaReferencia);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r FROM Reserva r
            WHERE r.habitacionId = :habitacionId
              AND r.fechaCheckIn < :checkOut
              AND r.fechaCheckOut > :checkIn
              AND (
                   r.estadoComercial IN ('CONFIRMADA', 'EN_HOSPEDAJE')
                   OR (r.estadoComercial = 'PRE_RESERVA' AND r.expiracionBloqueo > :ahora)
              )
            """)
    List<Reserva> buscarSolapamientosActivosConBloqueo(
            @Param("habitacionId") Long habitacionId,
            @Param("checkIn") LocalDate checkIn,
            @Param("checkOut") LocalDate checkOut,
            @Param("ahora") LocalDateTime ahora);

    @Query("""
            SELECT r FROM Reserva r
            WHERE r.habitacionId = :habitacionId
              AND r.fechaCheckIn < :checkOut
              AND r.fechaCheckOut > :checkIn
              AND (
                   r.estadoComercial IN ('CONFIRMADA', 'EN_HOSPEDAJE')
                   OR (r.estadoComercial = 'PRE_RESERVA' AND r.expiracionBloqueo > :ahora)
              )
            """)
    List<Reserva> buscarSolapamientosActivos(
            @Param("habitacionId") Long habitacionId,
            @Param("checkIn") LocalDate checkIn,
            @Param("checkOut") LocalDate checkOut,
            @Param("ahora") LocalDateTime ahora);

    @Query("""
            SELECT DISTINCT r.habitacionId FROM Reserva r
            WHERE r.fechaCheckIn < :checkOut
              AND r.fechaCheckOut > :checkIn
              AND (
                   r.estadoComercial IN ('CONFIRMADA', 'EN_HOSPEDAJE')
                   OR (r.estadoComercial = 'PRE_RESERVA' AND r.expiracionBloqueo > :ahora)
              )
            ORDER BY r.habitacionId ASC
            """)
    List<Long> buscarHabitacionesOcupadasEnRango(
            @Param("checkIn") LocalDate checkIn,
            @Param("checkOut") LocalDate checkOut,
            @Param("ahora") LocalDateTime ahora);
}
