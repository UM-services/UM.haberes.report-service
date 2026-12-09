package um.haberes.report.reports.recibo.application.service;

import java.nio.file.Path;

import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import um.haberes.report.reports.recibo.domain.ports.out.ReciboPdfRenderer;
import um.haberes.report.shared.domain.model.ReportFile;
import um.haberes.report.shared.domain.ports.out.ReportStorage;
import um.haberes.report.reports.recibo.infrastructure.client.ReciboClient;
import um.haberes.report.reports.recibo.domain.model.ReciboContenido;
import um.haberes.report.reports.recibo.domain.model.ReciboEmitido;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReciboPdfService {

    private final ReciboClient reciboClient;
    private final ReciboPdfRenderer renderer;
    private final ReportStorage storage;

    public ReportFile generar(Long reciboId) {
        return generar(reciboClient.find(reciboId), String.valueOf(reciboId));
    }

    public ReportFile generarPorCodigo(String codigo, String ip) {
        ReportFile file = generar(reciboClient.findByCodigoPublico(codigo, ip), codigo);
        try {
            reciboClient.registrarEventoPublico(codigo,
                    new ReciboClient.EventoPublicoRequest("PORTAL"), ip);
        } catch (Exception e) {
            log.warn("No se pudo registrar la descarga pública del recibo {}: {}",
                    codigo, e.getMessage());
        }
        return file;
    }

    private ReportFile generar(ReciboEmitido recibo, String clave) {
        ReciboContenido contenido = recibo.contenido();
        String nombre = nombre(contenido, recibo.reciboId());
        Path target = storage.resolve("recibo." + clave.replaceAll("[^A-Za-z0-9_-]", "_") + ".pdf");
        renderer.render(recibo, target);
        return storage.load(target, nombre, ReportFile.Format.PDF);
    }

    private String nombre(ReciboContenido contenido, Long reciboId) {
        String numero = contenido.numero() == null ? String.valueOf(reciboId) : contenido.numero();
        return "recibo." + numero.replaceAll("[\\\\/:*?\"<>|\\r\\n\\t]", "-") + ".pdf";
    }
}
