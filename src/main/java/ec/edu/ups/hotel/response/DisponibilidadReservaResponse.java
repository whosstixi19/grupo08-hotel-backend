package ec.edu.ups.hotel.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class DisponibilidadReservaResponse {

    @Schema(example = "2026-12-20", description = "Fecha consultada de Check-In")
    private LocalDate fechaCheckIn;

    @Schema(example = "2026-12-23", description = "Fecha consultada de Check-Out")
    private LocalDate fechaCheckOut;

    @Schema(example = "3", description = "Cantidad de noches calculadas en el rango")
    private long noches;

    @Schema(example = "101", description = "ID de la habitación evaluada (null si se consultó disponibilidad general)")
    private Long habitacionId;

    @Schema(example = "true", description = "Indica si la habitación consultada está libre de solapamientos y bloqueos")
    private boolean disponible;

    @Schema(description = "IDs de habitaciones que tienen reservas activas o Soft Lock vigente en el rango de fechas")
    private List<Long> habitacionesOcupadasIds = new ArrayList<>();

    @Schema(example = "La habitación 101 está disponible para el rango seleccionado")
    private String mensaje;

    public LocalDate getFechaCheckIn() {
        return fechaCheckIn;
    }

    public void setFechaCheckIn(LocalDate fechaCheckIn) {
        this.fechaCheckIn = fechaCheckIn;
    }

    public LocalDate getFechaCheckOut() {
        return fechaCheckOut;
    }

    public void setFechaCheckOut(LocalDate fechaCheckOut) {
        this.fechaCheckOut = fechaCheckOut;
    }

    public long getNoches() {
        return noches;
    }

    public void setNoches(long noches) {
        this.noches = noches;
    }

    public Long getHabitacionId() {
        return habitacionId;
    }

    public void setHabitacionId(Long habitacionId) {
        this.habitacionId = habitacionId;
    }

    public boolean isDisponible() {
        return disponible;
    }

    public void setDisponible(boolean disponible) {
        this.disponible = disponible;
    }

    public List<Long> getHabitacionesOcupadasIds() {
        return habitacionesOcupadasIds;
    }

    public void setHabitacionesOcupadasIds(List<Long> habitacionesOcupadasIds) {
        this.habitacionesOcupadasIds = habitacionesOcupadasIds;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }
}
