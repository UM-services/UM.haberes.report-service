package um.haberes.report.reports.recibo.infrastructure.render;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import org.openpdf.text.Image;
import um.haberes.report.reports.recibo.domain.model.ReciboContenido;

/** Gráfico de torta del costo laboral por rubro, generado como imagen PNG. */
final class PieChart {

    private static final Color[] COLORES = {
            new Color(52, 101, 164), new Color(117, 159, 209), new Color(99, 149, 99),
            new Color(219, 152, 73), new Color(180, 95, 95), new Color(150, 120, 180),
            new Color(120, 120, 120)
    };

    private PieChart() {
    }

    static Image image(List<ReciboContenido.Linea> lineas, int width, int height) throws IOException {
        Map<String, BigDecimal> totales = new LinkedHashMap<>();
        for (ReciboContenido.Linea linea : lineas) {
            if (linea == null || linea.importe() == null) {
                continue;
            }
            totales.merge(etiqueta(linea.rubro()), linea.importe(), BigDecimal::add);
        }
        BigDecimal total = totales.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);
        g.setFont(new Font("SansSerif", Font.PLAIN, 9));

        if (total.compareTo(BigDecimal.ZERO) == 0) {
            g.setColor(new Color(90, 90, 90));
            g.drawString("Sin contribuciones calculadas", 12, height / 2);
            g.dispose();
            return toImage(image);
        }

        int size = Math.min(height - 24, width / 2 - 12);
        int x = 8;
        int y = (height - size) / 2;
        double inicio = 0;
        int indice = 0;
        for (Map.Entry<String, BigDecimal> entry : totales.entrySet()) {
            double grados = entry.getValue().doubleValue() * 360.0 / total.doubleValue();
            g.setColor(COLORES[indice % COLORES.length]);
            g.fill(new Arc2D.Double(x, y, size, size, inicio, grados, Arc2D.PIE));
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(1f));
            g.draw(new Arc2D.Double(x, y, size, size, inicio, grados, Arc2D.PIE));
            inicio += grados;
            indice++;
        }

        int legendX = x + size + 14;
        int legendY = 18;
        indice = 0;
        for (Map.Entry<String, BigDecimal> entry : totales.entrySet()) {
            g.setColor(COLORES[indice % COLORES.length]);
            g.fillRect(legendX, legendY - 8, 9, 9);
            g.setColor(new Color(55, 55, 55));
            String valor = entry.getValue().setScale(2, RoundingMode.HALF_UP).toPlainString();
            g.drawString(entry.getKey() + "  $" + valor, legendX + 14, legendY);
            legendY += 15;
            indice++;
        }
        g.dispose();
        return toImage(image);
    }

    private static Image toImage(BufferedImage image) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return Image.getInstance(output.toByteArray());
    }

    private static String etiqueta(String rubro) {
        if (rubro == null) {
            return "Otros";
        }
        return switch (rubro) {
            case "SEGURIDAD_SOCIAL" -> "Seguridad social";
            case "OBRA_SOCIAL" -> "Obra social";
            case "INSSJP" -> "INSSJP";
            case "ART" -> "ART";
            case "SINDICAL" -> "Sindical";
            case "CAMARA" -> "Cámara";
            default -> "Otros";
        };
    }
}
