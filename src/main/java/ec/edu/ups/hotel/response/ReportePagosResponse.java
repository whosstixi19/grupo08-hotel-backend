package ec.edu.ups.hotel.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

public class ReportePagosResponse {
    private LocalDate desde;
    private LocalDate hasta;
    private long facturasEmitidas;
    private long facturasPagadas;
    private long facturasAnuladas;
    private long pagosAprobados;
    private long pagosRechazados;
    private BigDecimal totalIngresos = BigDecimal.ZERO;
    private Map<String, BigDecimal> ingresosPorMetodo = new LinkedHashMap<>();

    public LocalDate getDesde() {
        return desde;
    }

    public void setDesde(LocalDate desde) {
        this.desde = desde;
    }

    public LocalDate getHasta() {
        return hasta;
    }

    public void setHasta(LocalDate hasta) {
        this.hasta = hasta;
    }

    public long getFacturasEmitidas() {
        return facturasEmitidas;
    }

    public void setFacturasEmitidas(long facturasEmitidas) {
        this.facturasEmitidas = facturasEmitidas;
    }

    public long getFacturasPagadas() {
        return facturasPagadas;
    }

    public void setFacturasPagadas(long facturasPagadas) {
        this.facturasPagadas = facturasPagadas;
    }

    public long getFacturasAnuladas() {
        return facturasAnuladas;
    }

    public void setFacturasAnuladas(long facturasAnuladas) {
        this.facturasAnuladas = facturasAnuladas;
    }

    public long getPagosAprobados() {
        return pagosAprobados;
    }

    public void setPagosAprobados(long pagosAprobados) {
        this.pagosAprobados = pagosAprobados;
    }

    public long getPagosRechazados() {
        return pagosRechazados;
    }

    public void setPagosRechazados(long pagosRechazados) {
        this.pagosRechazados = pagosRechazados;
    }

    public BigDecimal getTotalIngresos() {
        return totalIngresos;
    }

    public void setTotalIngresos(BigDecimal totalIngresos) {
        this.totalIngresos = totalIngresos;
    }

    public Map<String, BigDecimal> getIngresosPorMetodo() {
        return ingresosPorMetodo;
    }

    public void setIngresosPorMetodo(Map<String, BigDecimal> ingresosPorMetodo) {
        this.ingresosPorMetodo = ingresosPorMetodo;
    }
}
