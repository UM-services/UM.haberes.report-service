package um.haberes.report.reports.comparacionremuneraciones.infrastructure.client;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import um.haberes.report.reports.comparacionremuneraciones.domain.model.LiquidacionRemuneracion;
import um.haberes.report.reports.comparacionremuneraciones.domain.ports.out.LiquidacionPeriodoCatalogPort;
import um.haberes.report.shared.infrastructure.client.haberes.core.client.LiquidacionClient;
import um.haberes.report.shared.infrastructure.client.haberes.core.dto.LiquidacionDto;

import java.util.List;
import java.util.Objects;

/**
 * Catálogo de liquidaciones del período para la comparación entre meses consecutivos.
 *
 * <p>Usa el mismo criterio que el legacy (`SheetService.comparaConsecutivos`): consulta
 * `/liquidacion/periodo/{anho}/{mes}/{limit}` con `limit=0` (sin límite), por lo que incluye
 * las liquidaciones generadas aunque todavía no estén acreditadas.
 */
@Component
@RequiredArgsConstructor
public class FeignLiquidacionPeriodoCatalogAdapter implements LiquidacionPeriodoCatalogPort {

    private static final int SIN_LIMITE = 0;

    private final LiquidacionClient liquidacionClient;
    private final ComparacionRemuneracionesMapper mapper;

    @Override
    public List<LiquidacionRemuneracion> findAllByPeriodo(Integer anho, Integer mes) {
        List<LiquidacionDto> dtos = liquidacionClient.findAllByPeriodo(anho, mes, SIN_LIMITE);
        if (dtos == null) {
            return List.of();
        }
        return dtos.stream().map(mapper::toDomain).filter(Objects::nonNull).toList();
    }
}
