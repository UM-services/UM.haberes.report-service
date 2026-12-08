package um.haberes.report.reports.recibo.infrastructure.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PathVariable;
import um.haberes.report.reports.recibo.domain.model.ReciboEmitido;
import um.haberes.report.reports.recibo.domain.model.ReciboResumen;

@FeignClient(name = "haberes-core-service/api/haberes/core/recibo")
public interface ReciboClient {

    @GetMapping("/{reciboId}")
    ReciboEmitido find(@PathVariable Long reciboId);

    @GetMapping("/lote/{jobId}/recibos")
    List<ReciboResumen> lote(@PathVariable String jobId);

    @GetMapping("/publico/{codigo}/recibo")
    ReciboEmitido findByCodigoPublico(@PathVariable String codigo,
                                      @RequestHeader("X-Forwarded-For") String ip);

    @PostMapping("/publico/{codigo}/evento")
    void registrarEventoPublico(@PathVariable String codigo, @RequestBody EventoPublicoRequest request,
                                @RequestHeader("X-Forwarded-For") String ip);

    record EventoPublicoRequest(String medio) {
    }
}
