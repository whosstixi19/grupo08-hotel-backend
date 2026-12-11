package ec.edu.ups.hotel.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "reserva")
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Column(name = "codigo_reserva", nullable = false, unique = true, length = 25)
    @Schema(example = "RES-2026-A1B2C3D4", description = "Código único de la reserva (se autogenera si se omite)")
    private String codigoReserva;

    @Column(name = "cliente_id", nullable = false)
    @Schema(example = "1", description = "ID del cliente/huésped asociado a la reserva")
    private Long clienteId;

    @Column(name = "habitacion_id", nullable = false)
    @Schema(example = "101", description = "ID de la habitación reservada")
    private Long habitacionId;

    @Column(name = "usuario_id")
    @Schema(example = "1", description = "ID opcional del usuario/recepcionista que gestiona la reserva")
    private Long usuarioId;

    @Column(name = "fecha_checkin", nullable = false)
    @Schema(example = "2026-12-20", description = "Fecha programada de ingreso (Check-In)")
    private LocalDate fechaCheckIn;

    @Column(name = "fecha_checkout", nullable = false)
    @Schema(example = "2026-12-23", description = "Fecha programada de salida (Check-Out)")
    private LocalDate fechaCheckOut;

    @Column(name = "fecha_creacion", nullable = false)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Fecha y hora de registro de la reserva")
    private LocalDateTime fechaCreacion;

    @Column(name = "estado_comercial", nullable = false, length = 20)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, example = "PRE_RESERVA",
            description = "Estado del ciclo de vida: PRE_RESERVA, CONFIRMADA, EN_HOSPEDAJE, FINALIZADA, CANCELADA o NO_SHOW")
    private String estadoComercial;

    @Column(name = "expiracion_bloqueo")
    @Schema(accessMode = Schema.AccessMode.READ_ONLY,
            description = "Fecha y hora límite del bloqueo temporal Soft Lock de 10 minutos (RF-06)")
    private LocalDateTime expiracionBloqueo;

    @Column(name = "monto_total", nullable = false, precision = 10, scale = 2)
    @Schema(example = "150.00", description = "Monto total estimado de la estadía (mayor a 0)")
    private BigDecimal montoTotal;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigoReserva() {
        return codigoReserva;
    }

    public void setCodigoReserva(String codigoReserva) {
        this.codigoReserva = codigoReserva;
    }

    public Long getClienteId() {
        return clienteId;
    }

    public void setClienteId(Long clienteId) {
        this.clienteId = clienteId;
    }

    public Long getHabitacionId() {
        return habitacionId;
    }

    public void setHabitacionId(Long habitacionId) {
        this.habitacionId = habitacionId;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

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

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public String getEstadoComercial() {
        return estadoComercial;
    }

    public void setEstadoComercial(String estadoComercial) {
        this.estadoComercial = estadoComercial;
    }

    public LocalDateTime getExpiracionBloqueo() {
        return expiracionBloqueo;
    }

    public void setExpiracionBloqueo(LocalDateTime expiracionBloqueo) {
        this.expiracionBloqueo = expiracionBloqueo;
    }

    public BigDecimal getMontoTotal() {
        return montoTotal;
    }

    public void setMontoTotal(BigDecimal montoTotal) {
        this.montoTotal = montoTotal;
    }
}
