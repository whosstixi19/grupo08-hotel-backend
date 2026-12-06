package ec.edu.ups.hotel.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "factura")
public class Factura {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    // shortcut: reservaId desacoplado de la entidad Reserva hasta integrar feature/reservas
    @Column(name = "reserva_id", nullable = false, unique = true)
    @Schema(example = "1", description = "ID de la reserva asociada")
    private Long reservaId;

    @Column(name = "numero_comprobante", nullable = false, unique = true, length = 50)
    @Schema(example = "FAC-2026-0001", description = "Número de comprobante único (se autogenera si se omite)")
    private String numeroComprobante;

    @Column(name = "fecha_emision", nullable = false)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime fechaEmision;

    @Column(nullable = false)
    @Schema(example = "2", description = "Cantidad de noches de hospedaje (RF-12)")
    private Integer noches;

    @Column(length = 255)
    @Schema(example = "Hospedaje Habitación Doble - 2 noches", description = "Detalle de noches de hospedaje")
    private String detalle;

    @Column(nullable = false, precision = 10, scale = 2)
    @Schema(example = "100.00", description = "Subtotal antes de impuestos")
    private BigDecimal subtotal;

    @Column(nullable = false, precision = 10, scale = 2)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, example = "15.00", description = "IVA calculado automáticamente")
    private BigDecimal iva;

    @Column(nullable = false, precision = 10, scale = 2)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, example = "115.00", description = "Total = subtotal + IVA")
    private BigDecimal total;

    @Column(nullable = false, length = 20)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, example = "EMITIDA", description = "EMITIDA, PAGADA o ANULADA")
    private String estado;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getReservaId() {
        return reservaId;
    }

    public void setReservaId(Long reservaId) {
        this.reservaId = reservaId;
    }

    public String getNumeroComprobante() {
        return numeroComprobante;
    }

    public void setNumeroComprobante(String numeroComprobante) {
        this.numeroComprobante = numeroComprobante;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(LocalDateTime fechaEmision) {
        this.fechaEmision = fechaEmision;
    }

    public Integer getNoches() {
        return noches;
    }

    public void setNoches(Integer noches) {
        this.noches = noches;
    }

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public BigDecimal getIva() {
        return iva;
    }

    public void setIva(BigDecimal iva) {
        this.iva = iva;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}
