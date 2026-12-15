package ec.edu.ups.hotel.model;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "cliente")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Column(name = "tipo_documento", nullable = false, length = 10)
    @Schema(example = "CEDULA", description = "Tipo de documento de identidad: CEDULA, PASAPORTE o RUC (RF-03)")
    private String tipoDocumento;

    @Column(name = "numero_documento", nullable = false, unique = true, length = 20)
    @Schema(example = "0102030405", description = "Número único de cédula, pasaporte o RUC (RF-03)")
    private String numeroDocumento;

    @Column(nullable = false, length = 60)
    @Schema(example = "María José", description = "Nombres del huésped")
    private String nombres;

    @Column(nullable = false, length = 60)
    @Schema(example = "Pérez Gómez", description = "Apellidos del huésped")
    private String apellidos;

    @Column(nullable = false, unique = true, length = 100)
    @Schema(example = "maria.perez@correo.com", description = "Correo electrónico único del cliente")
    private String email;

    @Column(length = 20)
    @Schema(example = "0991234567", description = "Teléfono de contacto del huésped")
    private String telefono;

    @Column(length = 60)
    @Schema(example = "Cuenca, Ecuador", description = "Ciudad o país de procedencia del huésped (RF-03)")
    private String procedencia;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTipoDocumento() {
        return tipoDocumento;
    }

    public void setTipoDocumento(String tipoDocumento) {
        this.tipoDocumento = tipoDocumento;
    }

    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    public void setNumeroDocumento(String numeroDocumento) {
        this.numeroDocumento = numeroDocumento;
    }

    public String getNombres() {
        return nombres;
    }

    public void setNombres(String nombres) {
        this.nombres = nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getProcedencia() {
        return procedencia;
    }

    public void setProcedencia(String procedencia) {
        this.procedencia = procedencia;
    }
}
