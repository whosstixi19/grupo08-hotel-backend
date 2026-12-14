package ec.edu.ups.hotel.service;

import ec.edu.ups.hotel.model.Habitacion;
import ec.edu.ups.hotel.model.repository.HabitacionRepository;
import ec.edu.ups.hotel.response.ErrorRest;
import ec.edu.ups.hotel.response.ResponseRest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class HabitacionServiceImpl implements HabitacionService {

    // Valores permitidos (SRS: RF-05 para tipos, RF-09 para estados físicos)
    private static final Set<String> TIPOS_VALIDOS = Set.of("SIMPLE", "DOBLE", "SUITE");
    private static final Set<String> ESTADOS_VALIDOS = Set.of("LIMPIA", "SUCIA", "EN_MANTENIMIENTO");
    private static final int CAPACIDAD_MAXIMA = 10;

    private final HabitacionRepository habitacionRepository;

    // Inyección por constructor: Spring entrega el repositorio automáticamente
    public HabitacionServiceImpl(HabitacionRepository habitacionRepository) {
        this.habitacionRepository = habitacionRepository;
    }

    @Override
    public ResponseRest<Habitacion> consultar(String tipo, Integer capacidad) {
        ResponseRest<Habitacion> response = new ResponseRest<>();

        if (capacidad != null && capacidad <= 0) {
            response.getErrors().add(new ErrorRest(400, "La capacidad debe ser mayor a 0", "capacidad"));
            return response;
        }
        String tipoFiltro = (tipo == null || tipo.isBlank()) ? null : tipo.trim().toUpperCase();

        // Recorre todas y deja solo las que cumplen los filtros enviados
        for (Habitacion h : habitacionRepository.findAll()) {
            boolean cumpleTipo = tipoFiltro == null || tipoFiltro.equals(h.getTipo());
            boolean cumpleCapacidad = capacidad == null || h.getCapacidad() >= capacidad;
            if (cumpleTipo && cumpleCapacidad) {
                response.getData().add(h);
            }
        }
        return response;
    }

    @Override
    public ResponseRest<Habitacion> consultarPorId(Long id) {
        ResponseRest<Habitacion> response = new ResponseRest<>();
        Optional<Habitacion> habitacion = habitacionRepository.findById(id);
        if (habitacion.isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "Habitación no encontrada con id: " + id, "id"));
            return response;
        }
        response.getData().add(habitacion.get());
        return response;
    }

    @Override
    public ResponseRest<Habitacion> consultarPorEstado(String estadoFisico) {
        ResponseRest<Habitacion> response = new ResponseRest<>();
        String estado = limpiar(estadoFisico).toUpperCase();
        if (!ESTADOS_VALIDOS.contains(estado)) {
            response.getErrors().add(new ErrorRest(400,
                    "Estado físico inválido. Use LIMPIA, SUCIA o EN_MANTENIMIENTO", "estadoFisico"));
            return response;
        }
        response.getData().addAll(habitacionRepository.findByEstadoFisico(estado));
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<Habitacion> crear(Habitacion habitacion) {
        ResponseRest<Habitacion> response = new ResponseRest<>();

        // 1. Validar formato de los datos (400 Bad Request)
        validarDatos(habitacion, response.getErrors());
        if (!response.getErrors().isEmpty()) {
            return response;
        }
        normalizar(habitacion);

        // 2. Validar que el número no esté repetido (409 Conflict)
        if (habitacionRepository.findByNumero(habitacion.getNumero()).isPresent()) {
            response.getErrors().add(new ErrorRest(409,
                    "Ya existe una habitación con el número " + habitacion.getNumero(), "numero"));
            return response;
        }

        // 3. Guardar (id en null para que la base de datos genere uno nuevo)
        habitacion.setId(null);
        response.getData().add(habitacionRepository.save(habitacion));
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<Habitacion> actualizar(Long id, Habitacion habitacion) {
        ResponseRest<Habitacion> response = new ResponseRest<>();

        Optional<Habitacion> existenteOpt = habitacionRepository.findById(id);
        if (existenteOpt.isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "Habitación no encontrada con id: " + id, "id"));
            return response;
        }

        validarDatos(habitacion, response.getErrors());
        if (!response.getErrors().isEmpty()) {
            return response;
        }
        normalizar(habitacion);

        // El número puede repetirse solo si es el de esta misma habitación
        Optional<Habitacion> mismoNumero = habitacionRepository.findByNumero(habitacion.getNumero());
        if (mismoNumero.isPresent() && !mismoNumero.get().getId().equals(id)) {
            response.getErrors().add(new ErrorRest(409,
                    "Ya existe otra habitación con el número " + habitacion.getNumero(), "numero"));
            return response;
        }

        Habitacion existente = existenteOpt.get();
        existente.setNumero(habitacion.getNumero());
        existente.setTipo(habitacion.getTipo());
        existente.setCapacidad(habitacion.getCapacidad());
        existente.setPrecioPorNoche(habitacion.getPrecioPorNoche());
        existente.setEstadoFisico(habitacion.getEstadoFisico());
        existente.setDescripcion(habitacion.getDescripcion());

        response.getData().add(habitacionRepository.save(existente));
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<Habitacion> cambiarEstado(Long id, String estadoFisico) {
        ResponseRest<Habitacion> response = new ResponseRest<>();

        String estado = limpiar(estadoFisico).toUpperCase();
        if (!ESTADOS_VALIDOS.contains(estado)) {
            response.getErrors().add(new ErrorRest(400,
                    "Estado físico inválido. Use LIMPIA, SUCIA o EN_MANTENIMIENTO", "estadoFisico"));
            return response;
        }

        Optional<Habitacion> existenteOpt = habitacionRepository.findById(id);
        if (existenteOpt.isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "Habitación no encontrada con id: " + id, "id"));
            return response;
        }

        Habitacion existente = existenteOpt.get();
        existente.setEstadoFisico(estado);
        response.getData().add(habitacionRepository.save(existente));
        return response;
    }

    @Override
    @Transactional
    public ResponseRest<Habitacion> eliminar(Long id) {
        ResponseRest<Habitacion> response = new ResponseRest<>();
        Optional<Habitacion> existenteOpt = habitacionRepository.findById(id);
        if (existenteOpt.isEmpty()) {
            response.getErrors().add(new ErrorRest(404, "Habitación no encontrada con id: " + id, "id"));
            return response;
        }
        Habitacion eliminada = existenteOpt.get();
        habitacionRepository.delete(eliminada);
        response.getData().add(eliminada);
        return response;
    }

    // ===== Métodos privados de apoyo =====

    // Revisa cada campo y agrega un ErrorRest (400) por cada problema encontrado. */
    private void validarDatos(Habitacion h, List<ErrorRest> errors) {
        if (h == null) {
            errors.add(new ErrorRest(400, "Los datos de la habitación son obligatorios", "habitacion"));
            return;
        }
        String numero = limpiar(h.getNumero());
        if (numero.isEmpty() || numero.length() > 10) {
            errors.add(new ErrorRest(400, "El número es obligatorio y debe tener máximo 10 caracteres", "numero"));
        }
        if (!TIPOS_VALIDOS.contains(limpiar(h.getTipo()).toUpperCase())) {
            errors.add(new ErrorRest(400, "Tipo inválido. Use SIMPLE, DOBLE o SUITE", "tipo"));
        }
        if (h.getCapacidad() == null || h.getCapacidad() < 1 || h.getCapacidad() > CAPACIDAD_MAXIMA) {
            errors.add(new ErrorRest(400, "La capacidad debe estar entre 1 y " + CAPACIDAD_MAXIMA, "capacidad"));
        }
        if (h.getPrecioPorNoche() == null || h.getPrecioPorNoche().compareTo(BigDecimal.ZERO) <= 0) {
            errors.add(new ErrorRest(400, "El precio por noche debe ser mayor a 0", "precioPorNoche"));
        }
        // El estado es opcional al crear; si viene, debe ser válido
        String estado = limpiar(h.getEstadoFisico()).toUpperCase();
        if (!estado.isEmpty() && !ESTADOS_VALIDOS.contains(estado)) {
            errors.add(new ErrorRest(400,
                    "Estado físico inválido. Use LIMPIA, SUCIA o EN_MANTENIMIENTO", "estadoFisico"));
        }
    }

    // Deja los textos en un formato uniforme (sin espacios extra y en mayúsculas). */
    private void normalizar(Habitacion h) {
        h.setNumero(limpiar(h.getNumero()));
        h.setTipo(limpiar(h.getTipo()).toUpperCase());
        String estado = limpiar(h.getEstadoFisico()).toUpperCase();
        // Si no se envía estado, una habitación nueva empieza LIMPIA
        h.setEstadoFisico(estado.isEmpty() ? "LIMPIA" : estado);
    }

    // Evita errores con null: devuelve "" si el texto es null y quita espacios sobrantes. */
    private String limpiar(String texto) {
        return texto == null ? "" : texto.trim();
    }
}