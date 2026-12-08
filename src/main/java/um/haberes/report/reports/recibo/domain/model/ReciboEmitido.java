package um.haberes.report.reports.recibo.domain.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ReciboEmitido(Long reciboId, String numero, Integer secuencia, Long legajoId,
                                Integer anho, Integer mes, String tipo, String estado,
                                OffsetDateTime fechaEmision, String hashContenido,
                                String codigoVerificacion, BigDecimal totalRemunerativo,
                                BigDecimal totalNoRemunerativo, BigDecimal totalDeduccion,
                                BigDecimal totalNeto, BigDecimal totalContribuciones,
                                ReciboContenido contenido) {
}
