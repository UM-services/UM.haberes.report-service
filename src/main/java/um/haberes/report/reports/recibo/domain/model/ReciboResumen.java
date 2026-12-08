package um.haberes.report.reports.recibo.domain.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ReciboResumen(Long reciboId, String numero, Long legajoId, Integer anho,
                            Integer mes, String tipo, String estado, OffsetDateTime fechaEmision,
                            BigDecimal totalNeto, BigDecimal totalContribuciones,
                            String codigoVerificacion) {
}
