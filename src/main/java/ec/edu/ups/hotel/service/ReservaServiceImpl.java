package ec.edu.ups.hotel.service;

import ec.edu.ups.hotel.model.Reserva;
import ec.edu.ups.hotel.model.repository.ReservaRepository;
import ec.edu.ups.hotel.response.DisponibilidadReservaResponse;
import ec.edu.ups.hotel.response.ErrorRest;
import ec.edu.ups.hotel.response.ResponseRest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class ReservaServiceImpl implements ReservaService {

    public static final String ESTADO_PRE_RESERVA = "PRE_RESERVA";
    public static final String ESTADO_CONFIRMADA = "CONFIRMADA";
    public static final String ESTADO_EN_HOSPEDAJE = "EN_HOSPEDAJE";
    public static final String ESTADO_FINALIZADA = "FINALIZADA";
    public static final String ESTADO_CANCELADA = "CANCELADA";
    public static final String ESTADO_NO_SHOW = "NO_SHOW";

    private static final Set<String> ESTADOS_VALIDOS = Set.of(
            ESTADO_PRE_RESERVA,
            ESTADO_CONFIRMADA,
            ESTADO_EN_HOSPEDAJE,
            ESTADO_FINALIZADA,
            ESTADO_CANCELADA,
            ESTADO_NO_SHOW
    );

    private final ReservaRepository reservaRepository;
    private final int minutosSoftLock;

    public ReservaServiceImpl(
            ReservaRepository reservaRepository,
            @Value("${hotel.reserva.softlock-minutos:10}") int minutosSoftLock) {
        this.reservaRepository = reservaRepository;
        this.minutosSoftLock = minutosSoftLock;
    }

    @Override
    @Transactional
    public ResponseRest<Reserva> consultar(String estado) {
        ResponseRest<Reserva> response = new ResponseRest<>();
        expirarPreReservasVencidas(LocalDateTime.now());

        if (estado == null || estado.isBlank()) {
            reservaRepository.findAll().forEach(response.getData()::add);
            return response;
        }

        String estadoNormalizado = estado.trim().toUpperCase();
        if (!ESTADOS_VALIDOS.contains(estadoNormalizado)) {
            response.getErrors().add(new ErrorRest(
                    400,
                    "Estado comercial inválido. Permitidos: PRE_RESERVA, CONFIRMADA, EN_HOSPEDAJE, FINALIZADA, CANCELADA, NO_SHOW",
                    "estado"));
            return response;
        }

        response.getData().addAll(reservaRepository.findByEstadoComercial(estadoNormalizado));
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<Reserva> consultarPorId(Long id) {
        ResponseRest<Reserva> response = new ResponseRest<>();
        Optional<Reserva> opt = reservaRepository.findById(id);
        if (opt.isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "Reserva no encontrada con id: " + id, "id"));
            return response;
        }

        Reserva reserva = verificarYActualizarExpiracion(opt.get(), LocalDateTime.now());
        response.getData().add(reserva);
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<Reserva> consultarPorCodigo(String codigoReserva) {
        ResponseRest<Reserva> response = new ResponseRest<>();
        if (codigoReserva == null || codigoReserva.isBlank()) {
            response.getErrors().add(new ErrorRest(400, "El código de reserva es obligatorio", "codigoReserva"));
            return response;
        }

        String codigoNormalizado = codigoReserva.trim().toUpperCase();
        Optional<Reserva> opt = reservaRepository.findByCodigoReserva(codigoNormalizado);
        if (opt.isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "Reserva no encontrada con código: " + codigoNormalizado, "codigoReserva"));
            return response;
        }

        Reserva reserva = verificarYActualizarExpiracion(opt.get(), LocalDateTime.now());
        response.getData().add(reserva);
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<Reserva> consultarPorCliente(Long clienteId) {
        ResponseRest<Reserva> response = new ResponseRest<>();
        if (clienteId == null || clienteId <= 0) {
            response.getErrors().add(new ErrorRest(400, "El ID del cliente debe ser mayor a 0", "clienteId"));
            return response;
        }

        expirarPreReservasVencidas(LocalDateTime.now());
        response.getData().addAll(reservaRepository.findByClienteIdOrderByFechaCheckInDescFechaCreacionDesc(clienteId));
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<DisponibilidadReservaResponse> consultarDisponibilidad(
            LocalDate checkIn,
            LocalDate checkOut,
            Long habitacionId) {
        ResponseRest<DisponibilidadReservaResponse> response = new ResponseRest<>();

        if (checkIn == null) {
            response.getErrors().add(new ErrorRest(400, "La fecha de check-in es obligatoria", "checkIn"));
        }
        if (checkOut == null) {
            response.getErrors().add(new ErrorRest(400, "La fecha de check-out es obligatoria", "checkOut"));
        }
        if (checkIn != null && checkOut != null && !checkOut.isAfter(checkIn)) {
            response.getErrors().add(new ErrorRest(400, "La fecha de check-out debe ser posterior a la fecha de check-in", "checkOut"));
        }
        if (habitacionId != null && habitacionId <= 0) {
            response.getErrors().add(new ErrorRest(400, "El ID de la habitación debe ser mayor a 0", "habitacionId"));
        }
        if (!response.getErrors().isEmpty()) {
            return response;
        }

        LocalDateTime ahora = LocalDateTime.now();
        expirarPreReservasVencidas(ahora);

        List<Long> ocupadas = reservaRepository.buscarHabitacionesOcupadasEnRango(checkIn, checkOut, ahora);

        DisponibilidadReservaResponse resultado = new DisponibilidadReservaResponse();
        resultado.setFechaCheckIn(checkIn);
        resultado.setFechaCheckOut(checkOut);
        resultado.setNoches(ChronoUnit.DAYS.between(checkIn, checkOut));
        resultado.setHabitacionId(habitacionId);
        resultado.setHabitacionesOcupadasIds(ocupadas);

        if (habitacionId != null) {
            boolean libre = !ocupadas.contains(habitacionId);
            resultado.setDisponible(libre);
            resultado.setMensaje(libre
                    ? "La habitación " + habitacionId + " está disponible para el rango seleccionado"
                    : "La habitación " + habitacionId + " no está disponible por reserva activa o bloqueo temporal (Soft Lock)");
        } else {
            resultado.setDisponible(true);
            resultado.setMensaje(ocupadas.isEmpty()
                    ? "No existen habitaciones con reservas cruzadas en el rango consultado"
                    : "Se identificaron " + ocupadas.size() + " habitación(es) ocupadas o con bloqueo temporal en el rango consultado");
        }

        response.getData().add(resultado);
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<Reserva> crearPreReserva(Reserva reserva) {
        ResponseRest<Reserva> response = new ResponseRest<>();

        if (reserva == null) {
            response.getErrors().add(new ErrorRest(400, "Los datos de la reserva son obligatorios", "reserva"));
            return response;
        }
        if (reserva.getClienteId() == null || reserva.getClienteId() <= 0) {
            response.getErrors().add(new ErrorRest(400, "El ID del cliente debe ser mayor a 0", "clienteId"));
        }
        if (reserva.getHabitacionId() == null || reserva.getHabitacionId() <= 0) {
            response.getErrors().add(new ErrorRest(400, "El ID de la habitación debe ser mayor a 0", "habitacionId"));
        }
        if (reserva.getUsuarioId() != null && reserva.getUsuarioId() <= 0) {
            response.getErrors().add(new ErrorRest(400, "El ID del usuario debe ser mayor a 0", "usuarioId"));
        }
        if (reserva.getFechaCheckIn() == null) {
            response.getErrors().add(new ErrorRest(400, "La fecha de check-in es obligatoria", "fechaCheckIn"));
        }
        if (reserva.getFechaCheckOut() == null) {
            response.getErrors().add(new ErrorRest(400, "La fecha de check-out es obligatoria", "fechaCheckOut"));
        }
        if (reserva.getFechaCheckIn() != null && reserva.getFechaCheckOut() != null) {
            if (reserva.getFechaCheckIn().isBefore(LocalDate.now())) {
                response.getErrors().add(new ErrorRest(400, "La fecha de check-in no puede ser anterior a la fecha actual", "fechaCheckIn"));
            }
            if (!reserva.getFechaCheckOut().isAfter(reserva.getFechaCheckIn())) {
                response.getErrors().add(new ErrorRest(400, "La fecha de check-out debe ser posterior a la fecha de check-in (mínimo 1 noche)", "fechaCheckOut"));
            }
        }
        if (reserva.getMontoTotal() == null || reserva.getMontoTotal().compareTo(BigDecimal.ZERO) <= 0) {
            response.getErrors().add(new ErrorRest(400, "El monto total debe ser mayor a 0", "montoTotal"));
        }
        if (!response.getErrors().isEmpty()) {
            return response;
        }

        LocalDateTime ahora = LocalDateTime.now();
        expirarPreReservasVencidas(ahora);

        String codigo = reserva.getCodigoReserva();
        if (codigo == null || codigo.isBlank()) {
            codigo = generarCodigoReserva();
        } else {
            codigo = codigo.trim().toUpperCase();
            if (codigo.length() > 25) {
                response.getErrors().add(new ErrorRest(400, "El código de reserva no puede superar 25 caracteres", "codigoReserva"));
                return response;
            }
            if (reservaRepository.findByCodigoReserva(codigo).isPresent()) {
                response.getErrors().add(new ErrorRest(409, "El código de reserva ya está registrado: " + codigo, "codigoReserva"));
                return response;
            }
        }

        List<Reserva> solapadas = reservaRepository.buscarSolapamientosActivosConBloqueo(
                reserva.getHabitacionId(),
                reserva.getFechaCheckIn(),
                reserva.getFechaCheckOut(),
                ahora
        );
        if (!solapadas.isEmpty()) {
            response.getErrors().add(new ErrorRest(
                    409,
                    "Overbooking bloqueado (RNF-01): la habitación " + reserva.getHabitacionId()
                            + " ya tiene una reserva activa o bloqueo temporal (Soft Lock) entre "
                            + reserva.getFechaCheckIn() + " y " + reserva.getFechaCheckOut(),
                    "habitacionId"));
            return response;
        }

        reserva.setId(null);
        reserva.setCodigoReserva(codigo);
        reserva.setFechaCreacion(ahora);
        reserva.setEstadoComercial(ESTADO_PRE_RESERVA);
        reserva.setExpiracionBloqueo(ahora.plusMinutes(minutosSoftLock));
        reserva.setMontoTotal(reserva.getMontoTotal().setScale(2, RoundingMode.HALF_UP));

        response.getData().add(reservaRepository.save(reserva));
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<Reserva> confirmar(Long id) {
        ResponseRest<Reserva> response = new ResponseRest<>();
        Optional<Reserva> opt = reservaRepository.findById(id);
        if (opt.isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "Reserva no encontrada con id: " + id, "id"));
            return response;
        }

        Reserva reserva = opt.get();
        LocalDateTime ahora = LocalDateTime.now();

        if (ESTADO_PRE_RESERVA.equals(reserva.getEstadoComercial())
                && reserva.getExpiracionBloqueo() != null
                && !reserva.getExpiracionBloqueo().isAfter(ahora)) {
            reserva.setEstadoComercial(ESTADO_CANCELADA);
            reserva.setExpiracionBloqueo(null);
            reservaRepository.save(reserva);
            response.getErrors().add(new ErrorRest(
                    409,
                    "El bloqueo temporal (Soft Lock de " + minutosSoftLock + " minutos) expiró; la reserva fue cancelada automáticamente y la habitación quedó disponible (RF-06)",
                    "expiracionBloqueo"));
            return response;
        }

        if (!ESTADO_PRE_RESERVA.equals(reserva.getEstadoComercial())) {
            response.getErrors().add(new ErrorRest(
                    409,
                    "Solo se puede confirmar una reserva en estado PRE_RESERVA (estado actual: " + reserva.getEstadoComercial() + ")",
                    "estadoComercial"));
            return response;
        }

        reserva.setEstadoComercial(ESTADO_CONFIRMADA);
        reserva.setExpiracionBloqueo(null);
        response.getData().add(reservaRepository.save(reserva));
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<Reserva> registrarCheckIn(Long id, String estadoFisicoHabitacion) {
        ResponseRest<Reserva> response = new ResponseRest<>();
        Optional<Reserva> opt = reservaRepository.findById(id);
        if (opt.isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "Reserva no encontrada con id: " + id, "id"));
            return response;
        }

        Reserva reserva = verificarYActualizarExpiracion(opt.get(), LocalDateTime.now());
        if (!ESTADO_CONFIRMADA.equals(reserva.getEstadoComercial())) {
            response.getErrors().add(new ErrorRest(
                    409,
                    "Solo se puede registrar Check-In para una reserva CONFIRMADA (estado actual: " + reserva.getEstadoComercial() + ")",
                    "estadoComercial"));
            return response;
        }

        if (estadoFisicoHabitacion != null && !estadoFisicoHabitacion.isBlank()) {
            String estadoHabitacion = estadoFisicoHabitacion.trim().toUpperCase();
            if (!"LIMPIA".equals(estadoHabitacion)) {
                response.getErrors().add(new ErrorRest(
                        409,
                        "No se puede registrar el Check-In: la habitación debe estar LIMPIA y se reportó en estado " + estadoHabitacion + " (RF-07)",
                        "estadoFisicoHabitacion"));
                return response;
            }
        }

        reserva.setEstadoComercial(ESTADO_EN_HOSPEDAJE);
        response.getData().add(reservaRepository.save(reserva));
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<Reserva> registrarCheckOut(Long id) {
        ResponseRest<Reserva> response = new ResponseRest<>();
        Optional<Reserva> opt = reservaRepository.findById(id);
        if (opt.isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "Reserva no encontrada con id: " + id, "id"));
            return response;
        }

        Reserva reserva = opt.get();
        if (!ESTADO_EN_HOSPEDAJE.equals(reserva.getEstadoComercial())) {
            response.getErrors().add(new ErrorRest(
                    409,
                    "Solo se puede registrar Check-Out para una reserva EN_HOSPEDAJE (estado actual: " + reserva.getEstadoComercial() + ")",
                    "estadoComercial"));
            return response;
        }

        reserva.setEstadoComercial(ESTADO_FINALIZADA);
        response.getData().add(reservaRepository.save(reserva));
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<Reserva> cancelar(Long id) {
        ResponseRest<Reserva> response = new ResponseRest<>();
        Optional<Reserva> opt = reservaRepository.findById(id);
        if (opt.isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "Reserva no encontrada con id: " + id, "id"));
            return response;
        }

        Reserva reserva = opt.get();
        String estadoActual = reserva.getEstadoComercial();

        if (ESTADO_CANCELADA.equals(estadoActual)) {
            response.getErrors().add(new ErrorRest(409, "La reserva ya se encuentra cancelada", "estadoComercial"));
            return response;
        }

        if (ESTADO_PRE_RESERVA.equals(estadoActual)) {
            reserva.setEstadoComercial(ESTADO_CANCELADA);
            reserva.setExpiracionBloqueo(null);
            response.getData().add(reservaRepository.save(reserva));
            return response;
        }

        if (ESTADO_CONFIRMADA.equals(estadoActual)) {
            if (!LocalDate.now().isBefore(reserva.getFechaCheckIn())) {
                response.getErrors().add(new ErrorRest(
                        409,
                        "Solo se puede cancelar una reserva confirmada antes de la fecha de llegada programada (RF-08)",
                        "fechaCheckIn"));
                return response;
            }
            reserva.setEstadoComercial(ESTADO_CANCELADA);
            reserva.setExpiracionBloqueo(null);
            response.getData().add(reservaRepository.save(reserva));
            return response;
        }

        response.getErrors().add(new ErrorRest(
                409,
                "No es posible cancelar una reserva en estado " + estadoActual,
                "estadoComercial"));
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<Reserva> marcarNoShow(Long id) {
        ResponseRest<Reserva> response = new ResponseRest<>();
        Optional<Reserva> opt = reservaRepository.findById(id);
        if (opt.isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "Reserva no encontrada con id: " + id, "id"));
            return response;
        }

        Reserva reserva = verificarYActualizarExpiracion(opt.get(), LocalDateTime.now());
        if (!ESTADO_CONFIRMADA.equals(reserva.getEstadoComercial())) {
            response.getErrors().add(new ErrorRest(
                    409,
                    "Solo se puede marcar No-Show sobre una reserva CONFIRMADA (estado actual: " + reserva.getEstadoComercial() + ")",
                    "estadoComercial"));
            return response;
        }

        if (LocalDate.now().isBefore(reserva.getFechaCheckIn())) {
            response.getErrors().add(new ErrorRest(
                    409,
                    "No se puede marcar No-Show antes de la fecha de llegada programada (RF-10)",
                    "fechaCheckIn"));
            return response;
        }

        reserva.setEstadoComercial(ESTADO_NO_SHOW);
        response.getData().add(reservaRepository.save(reserva));
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<Reserva> liberarBloqueosExpirados() {
        ResponseRest<Reserva> response = new ResponseRest<>();
        response.getData().addAll(expirarPreReservasVencidas(LocalDateTime.now()));
        return response;
    }

    private List<Reserva> expirarPreReservasVencidas(LocalDateTime referencia) {
        List<Reserva> vencidas = reservaRepository.findByEstadoComercialAndExpiracionBloqueoLessThanEqual(
                ESTADO_PRE_RESERVA,
                referencia
        );
        for (Reserva r : vencidas) {
            r.setEstadoComercial(ESTADO_CANCELADA);
            r.setExpiracionBloqueo(null);
            reservaRepository.save(r);
        }
        return vencidas;
    }

    private Reserva verificarYActualizarExpiracion(Reserva reserva, LocalDateTime referencia) {
        if (ESTADO_PRE_RESERVA.equals(reserva.getEstadoComercial())
                && reserva.getExpiracionBloqueo() != null
                && !reserva.getExpiracionBloqueo().isAfter(referencia)) {
            reserva.setEstadoComercial(ESTADO_CANCELADA);
            reserva.setExpiracionBloqueo(null);
            return reservaRepository.save(reserva);
        }
        return reserva;
    }

    private String generarCodigoReserva() {
        String sufijo = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return "RES-" + LocalDateTime.now().getYear() + "-" + sufijo;
    }
}
