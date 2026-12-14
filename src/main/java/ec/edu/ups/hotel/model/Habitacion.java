package ec.edu.ups.hotel.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

// @Entity: le dice a Spring que esta clase es una tabla de la base de datos
// @Table: el nombre que tendrá esa tabla
@Entity
@Table(name = "habitacion")
public class Habitacion {

    // @Id: es la llave primaria (identificador único de cada fila)
    // @GeneratedValue: la base de datos pone el número automáticamente (1, 2, 3...)
    // READ_ONLY: en Swagger no se pide al crear, porque se genera solo
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    // Número visible de la habitación (ej. "101"). unique = true: no se puede repetir
    @Column(nullable = false, unique = true, length = 10)
    @Schema(example = "101", description = "Número único de la habitación")
    private String numero;

    // Tipo de habitación, sirve para el filtro por tipo (RF-05)
    @Column(nullable = false, length = 20)
    @Schema(example = "DOBLE", description = "Tipo de habitación: SIMPLE, DOBLE o SUITE (RF-05)")
    private String tipo;

    // Cuántas personas caben, sirve para el filtro por capacidad (RF-05)
    @Column(nullable = false)
    @Schema(example = "2", description = "Número máximo de huéspedes (RF-05)")
    private Integer capacidad;

    // BigDecimal se usa para dinero porque no tiene errores de redondeo (double sí los tiene)
    @Column(name = "precio_por_noche", nullable = false, precision = 10, scale = 2)
    @Schema(example = "50.00", description = "Tarifa por noche en USD")
    private BigDecimal precioPorNoche;

    // Estado físico de la habitación (RF-09). Es distinto al estado de la reserva (decisión del SDD)
    @Column(name = "estado_fisico", nullable = false, length = 20)
    @Schema(example = "LIMPIA", description = "Estado físico: LIMPIA, SUCIA o EN_MANTENIMIENTO (RF-09)")
    private String estadoFisico;

    // Campo opcional (no tiene nullable = false)
    @Column(length = 255)
    @Schema(example = "Vista al jardín, cama matrimonial", description = "Descripción opcional")
    private String descripcion;

    // ===== Getters y Setters: métodos para leer (get) y cambiar (set) cada campo =====

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public Integer getCapacidad() {
        return capacidad;
    }

    public void setCapacidad(Integer capacidad) {
        this.capacidad = capacidad;
    }

    public BigDecimal getPrecioPorNoche() {
        return precioPorNoche;
    }

    public void setPrecioPorNoche(BigDecimal precioPorNoche) {
        this.precioPorNoche = precioPorNoche;
    }

    public String getEstadoFisico() {
        return estadoFisico;
    }

    public void setEstadoFisico(String estadoFisico) {
        this.estadoFisico = estadoFisico;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }
}