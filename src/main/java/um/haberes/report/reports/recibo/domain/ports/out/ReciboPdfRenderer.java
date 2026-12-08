package um.haberes.report.reports.recibo.domain.ports.out;

import java.nio.file.Path;

import um.haberes.report.reports.recibo.domain.model.ReciboEmitido;

public interface ReciboPdfRenderer {

    void render(ReciboEmitido recibo, Path target);
}
