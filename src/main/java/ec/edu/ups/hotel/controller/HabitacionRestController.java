package ec.edu.ups.hotel.controller;

import ec.edu.ups.hotel.model.Habitacion;
import ec.edu.ups.hotel.response.ResponseRest;
import ec.edu.ups.hotel.service.HabitacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// @RestController: esta clase responde peticiones HTTP con JSON
// @RequestMapping: todas las rutas empiezan con /api/v1/habitaciones
// @Tag: nombre de la sección que aparece en Swagger
@RestController
@RequestMapping("/api/v1/habitaciones")
@Tag(name = "Habitaciones", description = "Catálogo de habitaciones y estado físico (RF-05, RF-09)")
public class HabitacionRestController {

    private final HabitacionService habitacionService;

    public HabitacionRestController(HabitacionService habitacionService) {
        this.habitacionService = habitacionService;
    }

    @GetMapping
    @Operation(summary = "Listar habitaciones", description = "Filtros opcionales por tipo y capacidad mínima (RF-05).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista obtenida"),
            @ApiResponse(responseCode = "400", description = "Capacidad inválida")
    })
    public ResponseEntity<ResponseRest<Habitacion>> consultar(
            @Parameter(description = "SIMPLE, DOBLE o SUITE", example = "DOBLE")
            @RequestParam(required = false) String tipo,
            @Parameter(description = "Capacidad mínima de huéspedes", example = "2")
            @RequestParam(required = false) Integer capacidad) {
        return toResponseEntity(habitacionService.consultar(tipo, capacidad), HttpStatus.OK);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar habitación por ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Habitación encontrada"),
            @ApiResponse(responseCode = "404", description = "Habitación no encontrada")
    })
    public ResponseEntity<ResponseRest<Habitacion>> consultarPorId(@PathVariable Long id) {
        return toResponseEntity(habitacionService.consultarPorId(id), HttpStatus.OK);
    }

    @GetMapping("/estado/{estadoFisico}")
    @Operation(summary = "Listar por estado físico", description = "Ej.: SUCIA para que Limpieza vea qué cuartos atender (RF-09).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista obtenida"),
            @ApiResponse(responseCode = "400", description = "Estado físico inválido")
    })
    public ResponseEntity<ResponseRest<Habitacion>> consultarPorEstado(
            @Parameter(description = "LIMPIA, SUCIA o EN_MANTENIMIENTO", example = "SUCIA")
            @PathVariable String estadoFisico) {
        return toResponseEntity(habitacionService.consultarPorEstado(estadoFisico), HttpStatus.OK);
    }

    @PostMapping
    @Operation(summary = "Crear habitación", description = "Si no se envía estadoFisico, inicia como LIMPIA.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Habitación creada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "409", description = "Número de habitación duplicado")
    })
    public ResponseEntity<ResponseRest<Habitacion>> crear(@RequestBody Habitacion habitacion) {
        return toResponseEntity(habitacionService.crear(habitacion), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar habitación")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Habitación actualizada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "404", description = "Habitación no encontrada"),
            @ApiResponse(responseCode = "409", description = "Número de habitación duplicado")
    })
    public ResponseEntity<ResponseRest<Habitacion>> actualizar(@PathVariable Long id, @RequestBody Habitacion habitacion) {
        return toResponseEntity(habitacionService.actualizar(id, habitacion), HttpStatus.OK);
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Cambiar estado físico", description = "Permite a Limpieza y Recepción marcar LIMPIA, SUCIA o EN_MANTENIMIENTO (RF-09).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado"),
            @ApiResponse(responseCode = "400", description = "Estado físico inválido"),
            @ApiResponse(responseCode = "404", description = "Habitación no encontrada")
    })
    public ResponseEntity<ResponseRest<Habitacion>> cambiarEstado(
            @PathVariable Long id,
            @Parameter(description = "LIMPIA, SUCIA o EN_MANTENIMIENTO", example = "LIMPIA")
            @RequestParam String estadoFisico) {
        return toResponseEntity(habitacionService.cambiarEstado(id, estadoFisico), HttpStatus.OK);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar habitación")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Habitación eliminada"),
            @ApiResponse(responseCode = "404", description = "Habitación no encontrada")
    })
    public ResponseEntity<ResponseRest<Habitacion>> eliminar(@PathVariable Long id) {
        return toResponseEntity(habitacionService.eliminar(id), HttpStatus.OK);
    }

    // Si el Service devolvió errores, responde con el código del primer error (400, 404, 409).
    // Si no hay errores, responde con el código de éxito (200 o 201). Mismo patrón que FacturaRestController.
    private <T> ResponseEntity<ResponseRest<T>> toResponseEntity(ResponseRest<T> res, HttpStatus okStatus) {
        if (!res.getErrors().isEmpty()) {
            return ResponseEntity.status(res.getErrors().get(0).getCodigo()).body(res);
        }
        return ResponseEntity.status(okStatus).body(res);
    }
}