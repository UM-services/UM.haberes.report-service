package um.haberes.report.reports.recibo.infrastructure.web.controller;

import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import um.haberes.report.reports.recibo.application.service.ReciboPdfService;
import um.haberes.report.shared.domain.model.ReportFile;
import um.haberes.report.shared.infrastructure.web.ReportResponseBuilder;

/** Acceso del trabajador con el código del recibo como token de capacidad. */
@RestController
@RequestMapping("/api/haberes/report/publico/recibo")
@RequiredArgsConstructor
public class ReciboPublicoUiController {

    private final ReciboPdfService service;
    private final ReportResponseBuilder responseBuilder;

    @GetMapping("/pdf/{codigo}")
    public ResponseEntity<Resource> pdf(@PathVariable String codigo, HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) {
            ip = request.getRemoteAddr();
        }
        ReportFile file = service.generarPorCodigo(codigo, ip);
        return responseBuilder.inlinePdf(file);
    }
}
