package ec.edu.ups.hotel.controller;

import ec.edu.ups.hotel.response.ReportePagosResponse;
import ec.edu.ups.hotel.response.ResponseRest;
import ec.edu.ups.hotel.service.PagoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/reportes")
@Tag(name = "Reportes", description = "Reportes consolidados de facturación e ingresos (RF-15)")
public class ReporteRestController {

    private final PagoService pagoService;

    public ReporteRestController(PagoService pagoService) {
        this.pagoService = pagoService;
    }

    @GetMapping("/pagos")
    @Operation(
            summary = "Resumen de ingresos y facturación",
            description = "Calcula totales de facturas, pagos aprobados/rechazados e ingresos agrupados por método de pago. Permite filtrar opcionalmente por rango de fechas (YYYY-MM-DD)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reporte generado"),
            @ApiResponse(responseCode = "400", description = "Rango de fechas inválido")
    })
    public ResponseEntity<ResponseRest<ReportePagosResponse>> reportePagos(
            @Parameter(description = "Fecha inicial (YYYY-MM-DD)", example = "2026-12-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @Parameter(description = "Fecha final (YYYY-MM-DD)", example = "2026-12-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {

        ResponseRest<ReportePagosResponse> res = pagoService.generarReporte(desde, hasta);
        if (!res.getErrors().isEmpty()) {
            return ResponseEntity.status(res.getErrors().get(0).getCodigo()).body(res);
        }
        return ResponseEntity.ok(res);
    }
}
