package um.haberes.report.reports.recibo.application.service;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import um.haberes.report.reports.recibo.domain.model.ReciboEmitido;
import um.haberes.report.reports.recibo.domain.model.ReciboResumen;
import um.haberes.report.reports.recibo.domain.ports.out.ReciboPdfRenderer;
import um.haberes.report.reports.recibo.infrastructure.client.ReciboClient;
import um.haberes.report.shared.domain.model.ReportFile;
import um.haberes.report.shared.domain.ports.out.ReportStorage;

@Service
@RequiredArgsConstructor
public class ReciboLotePdfService {

    private final ReciboClient reciboClient;
    private final ReciboPdfRenderer renderer;
    private final ReportStorage storage;

    public ReportFile generarZip(String jobId) {
        List<ReciboResumen> recibos = reciboClient.lote(jobId);
        String nombre = "recibos." + jobId + ".zip";
        Path target = storage.resolve(nombre);
        try (OutputStream output = Files.newOutputStream(target);
             ZipOutputStream zip = new ZipOutputStream(output)) {
            for (ReciboResumen resumen : recibos) {
                ReciboEmitido recibo = reciboClient.find(resumen.reciboId());
                Path pdf = storage.resolve("recibo." + recibo.reciboId() + ".pdf");
                renderer.render(recibo, pdf);
                zip.putNextEntry(new ZipEntry("recibo-" + nombreArchivo(recibo) + ".pdf"));
                Files.copy(pdf, zip);
                zip.closeEntry();
                Files.deleteIfExists(pdf);
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar el ZIP del lote " + jobId, e);
        }
        return storage.load(target, nombre, ReportFile.Format.ZIP);
    }

    private String nombreArchivo(ReciboEmitido recibo) {
        String numero = recibo.numero() == null ? "recibo" : recibo.numero();
        String limpio = numero.replaceAll("[\\\\/:*?\"<>|\\r\\n\\t]", "-");
        return limpio + "-" + recibo.reciboId();
    }
}
