package ec.edu.ups.hotel.controller;

import ec.edu.ups.hotel.model.Reserva;
import ec.edu.ups.hotel.response.DisponibilidadReservaResponse;
import ec.edu.ups.hotel.response.ResponseRest;
import ec.edu.ups.hotel.service.ReservaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/reservas")
@Tag(name = "Reservas", description = "Gestión de reservas, disponibilidad sin solapamientos, Soft Lock de 10 min, Check-In/Out, cancelaciones y No-Show (RF-04 a RF-10, RNF-01)")
public class ReservaRestController {

    private final ReservaService reservaService;

    public ReservaRestController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @GetMapping
    @Operation(summary = "Listar reservas", description = "Retorna todas las reservas registradas o filtra por su estado comercial.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de reservas obtenido"),
            @ApiResponse(responseCode = "400", description = "Estado comercial inválido")
    })
    public ResponseEntity<ResponseRest<Reserva>> consultar(
            @Parameter(description = "Estado opcional: PRE_RESERVA, CONFIRMADA, EN_HOSPEDAJE, FINALIZADA, CANCELADA o NO_SHOW",
                    example = "CONFIRMADA")
            @RequestParam(required = false) String estado) {
        return toResponseEntity(reservaService.consultar(estado), HttpStatus.OK);
    }

    @GetMapping("/disponibilidad")
    @Operation(summary = "Consultar disponibilidad de fechas",
            description = "Verifica disponibilidad sin solapamientos ni bloqueos temporales activos para un rango checkIn/checkOut (RF-05, RNF-01).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Disponibilidad evaluada correctamente"),
            @ApiResponse(responseCode = "400", description = "Rango de fechas o parámetros inválidos")
    })
    public ResponseEntity<ResponseRest<DisponibilidadReservaResponse>> consultarDisponibilidad(
            @Parameter(description = "Fecha de llegada (YYYY-MM-DD)", example = "2026-12-20", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @Parameter(description = "Fecha de salida (YYYY-MM-DD)", example = "2026-12-23", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
            @Parameter(description = "ID opcional de una habitación específica a validar", example = "101")
            @RequestParam(required = false) Long habitacionId) {
        return toResponseEntity(reservaService.consultarDisponibilidad(checkIn, checkOut, habitacionId), HttpStatus.OK);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar reserva por ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reserva encontrada"),
            @ApiResponse(responseCode = "404", description = "Reserva no encontrada")
    })
    public ResponseEntity<ResponseRest<Reserva>> consultarPorId(@PathVariable Long id) {
        return toResponseEntity(reservaService.consultarPorId(id), HttpStatus.OK);
    }

    @GetMapping("/codigo/{codigoReserva}")
    @Operation(summary = "Consultar reserva por código único")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reserva encontrada"),
            @ApiResponse(responseCode = "404", description = "No existe reserva con ese código")
    })
    public ResponseEntity<ResponseRest<Reserva>> consultarPorCodigo(@PathVariable String codigoReserva) {
        return toResponseEntity(reservaService.consultarPorCodigo(codigoReserva), HttpStatus.OK);
    }

    @GetMapping("/cliente/{clienteId}")
    @Operation(summary = "Historial cronológico de reservas por cliente",
            description = "Lista cronológicamente todas las reservas pasadas, vigentes y canceladas vinculadas a un cliente (RF-04).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historial del cliente obtenido"),
            @ApiResponse(responseCode = "400", description = "ID de cliente inválido")
    })
    public ResponseEntity<ResponseRest<Reserva>> consultarPorCliente(@PathVariable Long clienteId) {
        return toResponseEntity(reservaService.consultarPorCliente(clienteId), HttpStatus.OK);
    }

    @PostMapping
    @Operation(summary = "Crear reserva con bloqueo temporal (Soft Lock 10 min)",
            description = "Crea una reserva en estado PRE_RESERVA reteniendo la habitación por 10 minutos y bloqueando cualquier solapamiento de fechas (RF-06, RNF-01).")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Pre-Reserva creada con bloqueo temporal activo"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o fechas inconsistentes"),
            @ApiResponse(responseCode = "409", description = "Conflicto por solapamiento de fechas (Overbooking) o código duplicado")
    })
    public ResponseEntity<ResponseRest<Reserva>> crear(@RequestBody Reserva reserva) {
        return toResponseEntity(reservaService.crearPreReserva(reserva), HttpStatus.CREATED);
    }

    @PatchMapping("/{id}/confirmar")
    @Operation(summary = "Confirmar reserva",
            description = "Pasa una PRE_RESERVA a CONFIRMADA si el bloqueo temporal de 10 minutos sigue vigente; si expiró, la cancela y libera la habitación (RF-06).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reserva confirmada exitosamente"),
            @ApiResponse(responseCode = "404", description = "Reserva no encontrada"),
            @ApiResponse(responseCode = "409", description = "Soft Lock expirado o estado no válido para confirmar")
    })
    public ResponseEntity<ResponseRest<Reserva>> confirmar(@PathVariable Long id) {
        return toResponseEntity(reservaService.confirmar(id), HttpStatus.OK);
    }

    @PatchMapping("/{id}/check-in")
    @Operation(summary = "Registrar Check-In",
            description = "Registra el ingreso del huésped pasando la reserva a EN_HOSPEDAJE solo si está CONFIRMADA y la habitación está LIMPIA (RF-07).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Check-In registrado correctamente"),
            @ApiResponse(responseCode = "404", description = "Reserva no encontrada"),
            @ApiResponse(responseCode = "409", description = "La reserva no está CONFIRMADA o la habitación no está LIMPIA")
    })
    public ResponseEntity<ResponseRest<Reserva>> checkIn(
            @PathVariable Long id,
            @Parameter(description = "Estado físico actual de la habitación (ej. LIMPIA, SUCIA, EN_MANTENIMIENTO)", example = "LIMPIA")
            @RequestParam(required = false) String estadoFisicoHabitacion) {
        return toResponseEntity(reservaService.registrarCheckIn(id, estadoFisicoHabitacion), HttpStatus.OK);
    }

    @PatchMapping("/{id}/check-out")
    @Operation(summary = "Registrar Check-Out",
            description = "Registra la salida del huésped pasando la reserva de EN_HOSPEDAJE a FINALIZADA (RF-07).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Check-Out registrado correctamente"),
            @ApiResponse(responseCode = "404", description = "Reserva no encontrada"),
            @ApiResponse(responseCode = "409", description = "La reserva no se encuentra EN_HOSPEDAJE")
    })
    public ResponseEntity<ResponseRest<Reserva>> checkOut(@PathVariable Long id) {
        return toResponseEntity(reservaService.registrarCheckOut(id), HttpStatus.OK);
    }

    @PatchMapping("/{id}/cancelar")
    @Operation(summary = "Cancelar reserva",
            description = "Anula una PRE_RESERVA o una reserva CONFIRMADA antes de la fecha de llegada, liberando las fechas para nuevas reservas (RF-08).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reserva cancelada y fechas liberadas"),
            @ApiResponse(responseCode = "404", description = "Reserva no encontrada"),
            @ApiResponse(responseCode = "409", description = "No se puede cancelar por estado actual o por haber alcanzado la fecha de llegada")
    })
    public ResponseEntity<ResponseRest<Reserva>> cancelar(@PathVariable Long id) {
        return toResponseEntity(reservaService.cancelar(id), HttpStatus.OK);
    }

    @PatchMapping("/{id}/no-show")
    @Operation(summary = "Marcar reserva como No-Show",
            description = "Marca como NO_SHOW una reserva CONFIRMADA cuyo huésped no registró su Check-In en la fecha de llegada (RF-10).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reserva marcada como NO_SHOW"),
            @ApiResponse(responseCode = "404", description = "Reserva no encontrada"),
            @ApiResponse(responseCode = "409", description = "La reserva no está CONFIRMADA o aún no llega su fecha de ingreso")
    })
    public ResponseEntity<ResponseRest<Reserva>> marcarNoShow(@PathVariable Long id) {
        return toResponseEntity(reservaService.marcarNoShow(id), HttpStatus.OK);
    }

    @PostMapping("/expirar-bloqueos")
    @Operation(summary = "Liberar bloqueos temporales expirados",
            description = "Cancela automáticamente todas las PRE_RESERVA cuyo Soft Lock de 10 minutos haya vencido, liberando sus habitaciones (RF-06).")
    @ApiResponse(responseCode = "200", description = "Bloqueos expirados procesados")
    public ResponseEntity<ResponseRest<Reserva>> liberarBloqueosExpirados() {
        return ResponseEntity.ok(reservaService.liberarBloqueosExpirados());
    }

    private <T> ResponseEntity<ResponseRest<T>> toResponseEntity(ResponseRest<T> res, HttpStatus okStatus) {
        if (!res.getErrors().isEmpty()) {
            int code = res.getErrors().get(0).getCodigo();
            return ResponseEntity.status(code).body(res);
        }
        return ResponseEntity.status(okStatus).body(res);
    }
}
