package ec.edu.ups.hotel.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "pago")
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "factura_id", nullable = false)
    @Schema(description = "Factura a la que corresponde el pago (enviar {\"id\": 1})")
    private Factura factura;

    @Column(name = "metodo_pago", nullable = false, length = 30)
    @Schema(example = "TARJETA", description = "TARJETA, EFECTIVO o TRANSFERENCIA")
    private String metodoPago;

    @Column(nullable = false, precision = 10, scale = 2)
    @Schema(example = "115.00", description = "Monto pagado (mayor a 0)")
    private BigDecimal monto;

    @Column(name = "fecha_pago", nullable = false)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime fechaPago;

    @Column(length = 100)
    @Schema(example = "TOK-PASARELA-987654", description = "Referencia transaccional o token de pasarela (nunca almacenar datos de tarjeta, RNF-03)")
    private String referencia;

    @Column(name = "estado_transaccion", nullable = false, length = 20)
    @Schema(example = "APROBADO", description = "APROBADO, RECHAZADO o PENDIENTE")
    private String estadoTransaccion;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Factura getFactura() {
        return factura;
    }

    public void setFactura(Factura factura) {
        this.factura = factura;
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(String metodoPago) {
        this.metodoPago = metodoPago;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public void setMonto(BigDecimal monto) {
        this.monto = monto;
    }

    public LocalDateTime getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(LocalDateTime fechaPago) {
        this.fechaPago = fechaPago;
    }

    public String getReferencia() {
        return referencia;
    }

    public void setReferencia(String referencia) {
        this.referencia = referencia;
    }

    public String getEstadoTransaccion() {
        return estadoTransaccion;
    }

    public void setEstadoTransaccion(String estadoTransaccion) {
        this.estadoTransaccion = estadoTransaccion;
    }
}
