package ec.edu.ups.hotel.controller;

import ec.edu.ups.hotel.model.Pago;
import ec.edu.ups.hotel.response.ResponseRest;
import ec.edu.ups.hotel.service.PagoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/pagos")
@Tag(name = "Pagos", description = "Registro y consulta de pagos vinculados a facturas (RF-11, RNF-03)")
public class PagoRestController {

    private final PagoService pagoService;

    public PagoRestController(PagoService pagoService) {
        this.pagoService = pagoService;
    }

    @GetMapping
    @Operation(summary = "Listar pagos", description = "Retorna todos los pagos registrados.")
    public ResponseEntity<ResponseRest<Pago>> consultar() {
        return ResponseEntity.ok(pagoService.consultar());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar pago por ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pago encontrado"),
            @ApiResponse(responseCode = "404", description = "Pago no encontrado")
    })
    public ResponseEntity<ResponseRest<Pago>> consultarPorId(@PathVariable Long id) {
        return toResponseEntity(pagoService.consultarPorId(id), HttpStatus.OK);
    }

    @GetMapping("/factura/{facturaId}")
    @Operation(summary = "Consultar pagos por factura", description = "Lista todos los pagos asociados a una factura.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de pagos obtenida"),
            @ApiResponse(responseCode = "404", description = "Factura no encontrada")
    })
    public ResponseEntity<ResponseRest<Pago>> consultarPorFactura(@PathVariable Long facturaId) {
        return toResponseEntity(pagoService.consultarPorFactura(facturaId), HttpStatus.OK);
    }

    @PostMapping
    @Operation(summary = "Registrar pago", description = "Registra un cobro (TARJETA, EFECTIVO o TRANSFERENCIA) usando referencia/token de pasarela. Cuando los pagos aprobados cubren el total, la factura pasa automáticamente a PAGADA.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Pago registrado correctamente"),
            @ApiResponse(responseCode = "400", description = "Error de validación o política PCI-DSS"),
            @ApiResponse(responseCode = "404", description = "Factura no encontrada"),
            @ApiResponse(responseCode = "409", description = "La factura está anulada o ya fue pagada")
    })
    public ResponseEntity<ResponseRest<Pago>> registrar(@RequestBody Pago pago) {
        return toResponseEntity(pagoService.registrar(pago), HttpStatus.CREATED);
    }

    private <T> ResponseEntity<ResponseRest<T>> toResponseEntity(ResponseRest<T> res, HttpStatus okStatus) {
        if (!res.getErrors().isEmpty()) {
            int code = res.getErrors().get(0).getCodigo();
            return ResponseEntity.status(code).body(res);
        }
        return ResponseEntity.status(okStatus).body(res);
    }
}
