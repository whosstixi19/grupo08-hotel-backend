package ec.edu.ups.hotel.service;

import ec.edu.ups.hotel.model.Habitacion;
import ec.edu.ups.hotel.response.ResponseRest;

/**
 * Contrato del módulo de habitaciones: define QUÉ operaciones existen.
 * El CÓMO se implementa en HabitacionServiceImpl.
 */
public interface HabitacionService {

    // Lista habitaciones con filtros opcionales por tipo y capacidad mínima (RF-05). */
    ResponseRest<Habitacion> consultar(String tipo, Integer capacidad);

    ResponseRest<Habitacion> consultarPorId(Long id);

    // Lista habitaciones por estado físico, p. ej. las SUCIAS para Limpieza (RF-09). */
    ResponseRest<Habitacion> consultarPorEstado(String estadoFisico);

    ResponseRest<Habitacion> crear(Habitacion habitacion);

    ResponseRest<Habitacion> actualizar(Long id, Habitacion habitacion);

    // Cambia solo el estado físico: LIMPIA, SUCIA o EN_MANTENIMIENTO (RF-09). */
    ResponseRest<Habitacion> cambiarEstado(Long id, String estadoFisico);

    ResponseRest<Habitacion> eliminar(Long id);
}