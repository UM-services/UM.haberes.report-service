package um.haberes.report.reports.recibo.infrastructure.render;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;
import org.springframework.test.util.ReflectionTestUtils;

import um.haberes.report.reports.recibo.domain.model.ReciboContenido;
import um.haberes.report.reports.recibo.domain.model.ReciboEmitido;

class ReciboPdfRendererImplTest {

    @TempDir
    Path tempDir;

    @Test
    void generaUnPdfConLasCuatroSecciones() throws Exception {
        ReciboPdfRendererImpl renderer = new ReciboPdfRendererImpl();
        ReflectionTestUtils.setField(renderer, "verificacionUrl", "https://haberes.local/recibo/verificar");

        ReciboContenido contenido = new ReciboContenido(2026, 11, "MENSUAL",
                "R-202611-MENSUAL-00001",
                new ReciboContenido.Empleador("Universidad de Mendoza", "30518594466",
                        "Boulogne Sur Mer 683", "Mendoza"),
                new ReciboContenido.Trabajador(1L, "20123456789", "12345678", "Pérez, Ana",
                        "Profesor Titular", "01/01/2020", ""),
                new ReciboContenido.Periodo("01/11/2026", "30/11/2026", "30/11/2026", "12/11/2026"),
                List.of(linea("REMUNERATIVO", "1", "Básico", "1000")),
                List.of(linea("NO_REMUNERATIVO", "97", "No remunerativo", "0")),
                List.of(linea("DEDUCCION", "61", "Jubilación", "110")),
                List.of(linea("CONTRIBUCION", "JUBPAT", "Jubilación patronal", "55.80")),
                new BigDecimal("1000.00"), BigDecimal.ZERO, new BigDecimal("110.00"),
                new BigDecimal("55.80"), new BigDecimal("890.00"), new BigDecimal("1055.80"));

        Path target = tempDir.resolve("recibo.pdf");
        renderer.render(new ReciboEmitido(10L, contenido.numero(), 1, 1L, 2026, 11,
                "MENSUAL", "EMITIDO", null, "a".repeat(64), "ABC123DEF456",
                new BigDecimal("1000.00"), BigDecimal.ZERO, new BigDecimal("110.00"),
                new BigDecimal("890.00"), new BigDecimal("55.80"), contenido), target);

        assertThat(Files.size(target)).isGreaterThan(1000);
        try (PdfReader reader = new PdfReader(target.toString())) {
            assertThat(reader.getNumberOfPages()).isEqualTo(1);
            String texto = new PdfTextExtractor(reader).getTextFromPage(1);
            assertThat(texto).contains("RECIBO DE HABERES", "Jubilación patronal",
                    "Neto a percibir", "R-202611-MENSUAL-00001");
        }
    }

    private ReciboContenido.Linea linea(String seccion, String codigo, String nombre,
                                           String importe) {
        return new ReciboContenido.Linea(seccion, codigo, nombre, BigDecimal.ONE, "U",
                new BigDecimal(importe), BigDecimal.ZERO, new BigDecimal(importe), null);
    }
}
