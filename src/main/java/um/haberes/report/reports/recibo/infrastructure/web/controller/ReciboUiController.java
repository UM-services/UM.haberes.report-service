package um.haberes.report.reports.recibo.infrastructure.web.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import um.haberes.report.reports.recibo.application.service.ReciboLotePdfService;
import um.haberes.report.reports.recibo.application.service.ReciboPdfService;
import um.haberes.report.shared.domain.model.ReportFile;
import um.haberes.report.shared.infrastructure.web.ReportResponseBuilder;

@RestController
@RequestMapping("/api/haberes/report/ui/recibo")
@RequiredArgsConstructor
public class ReciboUiController {

    private final ReciboPdfService service;
    private final ReciboLotePdfService loteService;
    private final ReportResponseBuilder responseBuilder;

    @GetMapping("/pdf/{reciboId}")
    public ResponseEntity<Resource> pdf(@PathVariable Long reciboId) {
        ReportFile file = service.generar(reciboId);
        return responseBuilder.inlinePdf(file);
    }

    @GetMapping("/zip/{jobId}")
    public ResponseEntity<Resource> zip(@PathVariable String jobId) {
        ReportFile file = loteService.generarZip(jobId);
        return responseBuilder.attachment(file);
    }
}
