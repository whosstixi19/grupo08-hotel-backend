package ec.edu.ups.hotel;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@OpenAPIDefinition(
        info = @Info(
                title = "API Sistema de Gestión y Reserva de Hoteles - Grupo 08",
                version = "1.0.0",
                description = "Backend REST en Spring Boot (UPS - Ingeniería de Software, Tarea T02.03).",
                contact = @Contact(name = "Grupo 08 - UPS")
        )
)
public class HotelApplication {

    public static void main(String[] args) {
        SpringApplication.run(HotelApplication.class, args);
    }
}
