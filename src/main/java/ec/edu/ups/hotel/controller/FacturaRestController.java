package ec.edu.ups.hotel.controller;

import ec.edu.ups.hotel.model.Factura;
import ec.edu.ups.hotel.response.ResponseRest;
import ec.edu.ups.hotel.service.FacturaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/facturas")
@Tag(name = "Facturación", description = "Emisión, consulta y anulación de facturas (RF-12)")
public class FacturaRestController {

    private final FacturaService facturaService;

    public FacturaRestController(FacturaService facturaService) {
        this.facturaService = facturaService;
    }

    @GetMapping
    @Operation(summary = "Listar facturas", description = "Retorna todas las facturas registradas.")
    public ResponseEntity<ResponseRest<Factura>> consultar() {
        return ResponseEntity.ok(facturaService.consultar());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar factura por ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Factura encontrada"),
            @ApiResponse(responseCode = "404", description = "Factura no encontrada")
    })
    public ResponseEntity<ResponseRest<Factura>> consultarPorId(@PathVariable Long id) {
        return toResponseEntity(facturaService.consultarPorId(id), HttpStatus.OK);
    }

    @GetMapping("/reserva/{reservaId}")
    @Operation(summary = "Consultar factura por reserva", description = "Busca la factura asociada a una reserva específica.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Factura encontrada"),
            @ApiResponse(responseCode = "404", description = "No existe factura para esa reserva")
    })
    public ResponseEntity<ResponseRest<Factura>> consultarPorReserva(@PathVariable Long reservaId) {
        return toResponseEntity(facturaService.consultarPorReserva(reservaId), HttpStatus.OK);
    }

    @PostMapping
    @Operation(summary = "Emitir factura", description = "Genera una factura con cálculo automático de IVA y total (RF-12).")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Factura emitida correctamente"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "409", description = "Ya existe factura para la reserva o número de comprobante duplicado")
    })
    public ResponseEntity<ResponseRest<Factura>> emitir(@RequestBody Factura factura) {
        return toResponseEntity(facturaService.emitir(factura), HttpStatus.CREATED);
    }

    @PatchMapping("/{id}/anular")
    @Operation(summary = "Anular factura", description = "Anula una factura emitida siempre que no tenga pagos aprobados.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Factura anulada"),
            @ApiResponse(responseCode = "404", description = "Factura no encontrada"),
            @ApiResponse(responseCode = "409", description = "Factura ya anulada o con pagos aprobados")
    })
    public ResponseEntity<ResponseRest<Factura>> anular(@PathVariable Long id) {
        return toResponseEntity(facturaService.anular(id), HttpStatus.OK);
    }

    private <T> ResponseEntity<ResponseRest<T>> toResponseEntity(ResponseRest<T> res, HttpStatus okStatus) {
        if (!res.getErrors().isEmpty()) {
            int code = res.getErrors().get(0).getCodigo();
            return ResponseEntity.status(code).body(res);
        }
        return ResponseEntity.status(okStatus).body(res);
    }
}
