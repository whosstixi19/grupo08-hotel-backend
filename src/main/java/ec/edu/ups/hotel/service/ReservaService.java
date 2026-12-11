package ec.edu.ups.hotel.service;

import ec.edu.ups.hotel.model.Reserva;
import ec.edu.ups.hotel.response.DisponibilidadReservaResponse;
import ec.edu.ups.hotel.response.ResponseRest;

import java.time.LocalDate;

public interface ReservaService {

    ResponseRest<Reserva> consultar(String estado);

    ResponseRest<Reserva> consultarPorId(Long id);

    ResponseRest<Reserva> consultarPorCodigo(String codigoReserva);

    ResponseRest<Reserva> consultarPorCliente(Long clienteId);

    ResponseRest<DisponibilidadReservaResponse> consultarDisponibilidad(LocalDate checkIn, LocalDate checkOut, Long habitacionId);

    ResponseRest<Reserva> crearPreReserva(Reserva reserva);

    ResponseRest<Reserva> confirmar(Long id);

    ResponseRest<Reserva> registrarCheckIn(Long id, String estadoFisicoHabitacion);

    ResponseRest<Reserva> registrarCheckOut(Long id);

    ResponseRest<Reserva> cancelar(Long id);

    ResponseRest<Reserva> marcarNoShow(Long id);

    ResponseRest<Reserva> liberarBloqueosExpirados();
}
