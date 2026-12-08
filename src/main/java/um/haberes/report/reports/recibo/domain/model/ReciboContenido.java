package um.haberes.report.reports.recibo.domain.model;

import java.math.BigDecimal;
import java.util.List;

public record ReciboContenido(Integer anho, Integer mes, String tipo, String numero,
                                 Empleador empleador, Trabajador trabajador, Periodo periodo,
                                 List<Linea> remunerativos, List<Linea> noRemunerativos,
                                 List<Linea> deducciones, List<Linea> contribuciones,
                                 BigDecimal totalRemunerativo, BigDecimal totalNoRemunerativo,
                                 BigDecimal totalDeduccion, BigDecimal totalContribuciones,
                                 BigDecimal neto, BigDecimal costoTotalEmpleador) {

    public record Empleador(String razonSocial, String cuit, String domicilio, String localidad) {
    }

    public record Trabajador(Long legajoId, String cuil, String documento, String apellidoNombre,
                             String categoria, String fechaIngreso, String antiguedad) {
    }

    public record Periodo(String fechaDesde, String fechaHasta, String fechaPago,
                          String fechaDeposito) {
    }

    public record Linea(String seccion, String codigo, String nombre, BigDecimal cantidad,
                        String unidad, BigDecimal baseCalculo, BigDecimal porcentaje,
                        BigDecimal importe, String rubro) {
    }
}
