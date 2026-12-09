package um.haberes.report.reports.recibo.infrastructure.render;

import java.awt.Color;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.util.List;

import org.openpdf.text.Document;
import org.openpdf.text.DocumentException;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.Image;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;
import um.haberes.report.reports.recibo.domain.ports.out.ReciboPdfRenderer;
import um.haberes.report.shared.domain.model.NumerosEnLetras;
import um.haberes.report.reports.recibo.domain.model.ReciboContenido;
import um.haberes.report.reports.recibo.domain.model.ReciboContenido.Linea;
import um.haberes.report.reports.recibo.domain.model.ReciboEmitido;

@Component
@Slf4j
public class ReciboPdfRendererImpl implements ReciboPdfRenderer {

    private static final DecimalFormat MONTO = new DecimalFormat("#,##0.00");
    private static final Color FONDO = new Color(235, 238, 242);
    private static final Font F7 = new Font(Font.HELVETICA, 7);
    private static final Font F7B = new Font(Font.HELVETICA, 7, Font.BOLD);
    private static final Font F8 = new Font(Font.HELVETICA, 8);
    private static final Font F8B = new Font(Font.HELVETICA, 8, Font.BOLD);
    private static final Font F9 = new Font(Font.HELVETICA, 9);
    private static final Font F10B = new Font(Font.HELVETICA, 10, Font.BOLD);
    private static final Font F12B = new Font(Font.HELVETICA, 12, Font.BOLD);

    @Value("${app.recibo.verificacion-url:https://haberes.um.edu.ar/verificar-recibo}")
    private String verificacionUrl;

    @Override
    public void render(ReciboEmitido recibo, Path target) {
        ReciboContenido contenido = recibo.contenido();
        Document document = new Document(PageSize.A4, 28, 28, 28, 34);
        try (OutputStream output = Files.newOutputStream(target)) {
            PdfWriter.getInstance(document, output);
            document.open();
            header(document, contenido);
            identificacion(document, contenido);
            costoEmpleador(document, contenido);
            conceptos(document, "3.1 Remunerativos", contenido.remunerativos(),
                    contenido.totalRemunerativo());
            conceptos(document, "3.2 No remunerativos", contenido.noRemunerativos(),
                    contenido.totalNoRemunerativo());
            conceptos(document, "3.3 Deducciones", contenido.deducciones(),
                    contenido.totalDeduccion());
            neto(document, contenido);
            pie(document, contenido, recibo.codigoVerificacion(), recibo.hashContenido());
            document.close();
        } catch (IOException | DocumentException e) {
            throw new IllegalStateException("No se pudo generar el recibo " + contenido.numero(), e);
        }
    }

    private void header(Document document, ReciboContenido contenido)
            throws DocumentException {
        PdfPTable header = new PdfPTable(new float[]{1, 4});
        header.setWidthPercentage(100);
        PdfPCell logo = new PdfPCell();
        logo.setBorder(Rectangle.NO_BORDER);
        try {
            Image image = Image.getInstance("marca_um.png");
            image.scaleToFit(80, 60);
            logo.addElement(image);
        } catch (IOException e) {
            log.debug("Sin logo institucional: {}", e.getMessage());
        }
        header.addCell(logo);

        ReciboContenido.Empleador empleador = contenido.empleador();
        Paragraph paragraph = new Paragraph();
        paragraph.add(new Phrase(empleador == null ? "" : text(empleador.razonSocial()), F12B));
        if (empleador != null) {
            paragraph.add(new Phrase("\nCUIT: " + text(empleador.cuit()), F8));
            paragraph.add(new Phrase("\n" + text(empleador.domicilio()), F8));
            if (empleador.localidad() != null && !empleador.localidad().isBlank()) {
                paragraph.add(new Phrase(" - " + empleador.localidad(), F8));
            }
        }
        PdfPCell right = new PdfPCell(paragraph);
        right.setBorder(Rectangle.NO_BORDER);
        right.setHorizontalAlignment(Element.ALIGN_RIGHT);
        header.addCell(right);
        document.add(header);

        Paragraph title = new Paragraph("RECIBO DE HABERES", F12B);
        title.setAlignment(Element.ALIGN_CENTER);
        document.add(title);
        Paragraph subtitle = new Paragraph("Período " + contenido.mes() + "/" + contenido.anho()
                + "    Recibo N° " + text(contenido.numero()) + "    Tipo " + text(contenido.tipo()), F9);
        subtitle.setAlignment(Element.ALIGN_CENTER);
        document.add(subtitle);
        document.add(new Paragraph(" ", F7));
    }

    private void identificacion(Document document, ReciboContenido contenido)
            throws DocumentException {
        section(document, "1. Identificación");
        ReciboContenido.Trabajador trabajador = contenido.trabajador();
        ReciboContenido.Periodo periodo = contenido.periodo();
        PdfPTable table = new PdfPTable(new float[]{2, 4, 2, 4});
        table.setWidthPercentage(100);
        pair(table, "Trabajador", trabajador == null ? "" : text(trabajador.apellidoNombre()));
        pair(table, "CUIL", trabajador == null ? "" : text(trabajador.cuil()));
        pair(table, "Documento", trabajador == null ? "" : text(trabajador.documento()));
        pair(table, "Legajo", trabajador == null ? "" : text(trabajador.legajoId()));
        pair(table, "Categoría", trabajador == null ? "" : text(trabajador.categoria()));
        pair(table, "Fecha de ingreso", trabajador == null ? "" : text(trabajador.fechaIngreso()));
        pair(table, "Período", periodo == null ? "" : text(periodo.fechaDesde())
                + " al " + text(periodo.fechaHasta()));
        pair(table, "Fecha de pago", periodo == null ? "" : text(periodo.fechaPago()));
        document.add(table);
    }

    private void costoEmpleador(Document document, ReciboContenido contenido)
            throws DocumentException, IOException {
        section(document, "2. Contribuciones y costo del empleador");
        PdfPTable tabla = new PdfPTable(new float[]{1.7f, 4.3f, 2.2f, 1.3f, 2.2f});
        tabla.setWidthPercentage(100);
        header(tabla, "Código", "Concepto", "Base", "Tasa", "Importe");
        for (Linea linea : contenido.contribuciones()) {
            row(tabla, text(linea.codigo()), text(linea.nombre()), money(linea.baseCalculo()),
                    tasa(linea.porcentaje()), money(linea.importe()));
        }
        if (contenido.contribuciones().isEmpty()) {
            PdfPCell empty = new PdfPCell(new Phrase("Sin contribuciones configuradas", F8));
            empty.setColspan(5);
            empty.setHorizontalAlignment(Element.ALIGN_CENTER);
            tabla.addCell(empty);
        }
        totalRow(tabla, 5, "Total contribuciones", contenido.totalContribuciones());

        PdfPTable contenedor = new PdfPTable(new float[]{3.2f, 1.8f});
        contenedor.setWidthPercentage(100);
        PdfPCell left = new PdfPCell(tabla);
        left.setBorder(Rectangle.NO_BORDER);
        contenedor.addCell(left);
        PdfPCell right = new PdfPCell(PieChart.image(contenido.contribuciones(), 250, 120));
        right.setBorder(Rectangle.NO_BORDER);
        right.setHorizontalAlignment(Element.ALIGN_CENTER);
        contenedor.addCell(right);
        document.add(contenedor);
    }

    private void conceptos(Document document, String titulo, List<Linea> lineas, BigDecimal total)
            throws DocumentException {
        section(document, titulo);
        PdfPTable table = new PdfPTable(new float[]{1.2f, 4.5f, 1.3f, 1.1f, 2f, 1.2f, 2f});
        table.setWidthPercentage(100);
        header(table, "Código", "Concepto", "Cant.", "Unidad", "Base", "%", "Importe");
        for (Linea linea : lineas) {
            row(table, text(linea.codigo()), text(linea.nombre()), cantidad(linea.cantidad()),
                    text(linea.unidad()), money(linea.baseCalculo()), tasa(linea.porcentaje()),
                    money(linea.importe()));
        }
        totalRow(table, 7, "Total " + titulo.toLowerCase(), total);
        document.add(table);
    }

    private void neto(Document document, ReciboContenido contenido) throws DocumentException {
        section(document, "4. Sueldo neto");
        PdfPTable table = new PdfPTable(new float[]{3, 2});
        table.setWidthPercentage(60);
        table.setHorizontalAlignment(Element.ALIGN_RIGHT);
        pairRight(table, "Remuneración bruta", contenido.totalRemunerativo());
        pairRight(table, "No remunerativo", contenido.totalNoRemunerativo());
        pairRight(table, "Deducciones", contenido.totalDeduccion());
        pairRight(table, "Neto a percibir", contenido.neto());
        document.add(table);
        Paragraph letras = new Paragraph("Son pesos: "
                + NumerosEnLetras.convertir(contenido.neto()), F9);
        letras.setAlignment(Element.ALIGN_RIGHT);
        document.add(letras);
    }

    private void pie(Document document, ReciboContenido contenido, String codigo,
            String hashContenido) throws DocumentException {
        document.add(new Paragraph(" ", F7));
        Paragraph hash = new Paragraph("Hash SHA-256: " + text(hashContenido), F7);
        document.add(hash);
        if (codigo != null && !codigo.isBlank()) {
            document.add(new Paragraph("Código de verificación: " + codigo
                    + " · Portal: https://haberes.um.edu.ar/mi-recibo", F7));
        }
        PdfPTable footer = new PdfPTable(new float[]{5, 1});
        footer.setWidthPercentage(100);
        Paragraph detalle = new Paragraph();
        detalle.add(new Phrase("Costo total empleador: $" + money(contenido.costoTotalEmpleador()), F8));
        detalle.add(new Phrase("\nDocumento generado desde el snapshot inmutable del recibo.", F7));
        PdfPCell left = new PdfPCell(detalle);
        left.setBorder(Rectangle.NO_BORDER);
        footer.addCell(left);

        PdfPCell qrCell = new PdfPCell();
        qrCell.setBorder(Rectangle.NO_BORDER);
        try {
            String url = codigo == null || codigo.isBlank() ? verificacionUrl
                    : verificacionUrl + "/" + codigo;
            Image qr = QrCode.image(url, 80);
            qrCell.addElement(qr);
        } catch (Exception e) {
            log.debug("No se pudo generar el QR: {}", e.getMessage());
        }
        footer.addCell(qrCell);
        document.add(footer);
    }

    private void section(Document document, String titulo) throws DocumentException {
        Paragraph paragraph = new Paragraph(titulo, F10B);
        paragraph.setSpacingBefore(6);
        paragraph.setSpacingAfter(2);
        document.add(paragraph);
    }

    private void pair(PdfPTable table, String label, String value) {
        table.addCell(labelCell(label));
        table.addCell(valueCell(value));
    }

    private void pairRight(PdfPTable table, String label, BigDecimal value) {
        PdfPCell l = new PdfPCell(new Phrase(label, F8));
        l.setBorder(Rectangle.BOTTOM);
        l.setPadding(3);
        table.addCell(l);
        PdfPCell v = new PdfPCell(new Phrase("$ " + money(value), F8B));
        v.setBorder(Rectangle.BOTTOM);
        v.setHorizontalAlignment(Element.ALIGN_RIGHT);
        v.setPadding(3);
        table.addCell(v);
    }

    private PdfPCell labelCell(String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, F7B));
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBackgroundColor(FONDO);
        cell.setPadding(2);
        return cell;
    }

    private PdfPCell valueCell(String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, F8));
        cell.setBorder(Rectangle.BOTTOM);
        cell.setPadding(2);
        return cell;
    }

    private void header(PdfPTable table, String... values) {
        for (String value : values) {
            PdfPCell cell = new PdfPCell(new Phrase(value, F7B));
            cell.setBackgroundColor(FONDO);
            cell.setPadding(3);
            table.addCell(cell);
        }
    }

    private void row(PdfPTable table, String... values) {
        for (String value : values) {
            PdfPCell cell = new PdfPCell(new Phrase(value, F7));
            cell.setPadding(1);
            table.addCell(cell);
        }
    }

    private void totalRow(PdfPTable table, int colspan, String label, BigDecimal value) {
        PdfPCell cell = new PdfPCell(new Phrase(label, F8B));
        cell.setColspan(colspan - 1);
        cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        cell.setBackgroundColor(FONDO);
        table.addCell(cell);
        PdfPCell total = new PdfPCell(new Phrase("$ " + money(value), F8B));
        total.setHorizontalAlignment(Element.ALIGN_RIGHT);
        total.setBackgroundColor(FONDO);
        table.addCell(total);
    }

    private String money(BigDecimal value) {
        return MONTO.format(value == null ? BigDecimal.ZERO : value);
    }

    private String tasa(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString() + "%";
    }

    private String cantidad(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString();
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value);
    }
}
