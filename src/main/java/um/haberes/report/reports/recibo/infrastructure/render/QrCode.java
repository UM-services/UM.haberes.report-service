package um.haberes.report.reports.recibo.infrastructure.render;

import java.io.ByteArrayOutputStream;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import org.openpdf.text.Image;

/** QR de verificación del recibo. */
final class QrCode {

    private QrCode() {
    }

    static Image image(String texto, int size) throws Exception {
        BitMatrix matrix = new QRCodeWriter().encode(texto, BarcodeFormat.QR_CODE, size, size);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        MatrixToImageWriter.writeToStream(matrix, "PNG", output);
        return Image.getInstance(output.toByteArray());
    }
}
