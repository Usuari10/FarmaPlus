package util;

import config.EmpresaConfig;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

final class PdfSupport {
    static final PDFont REGULAR = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    static final PDFont BOLD = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    static final PDFont ITALIC = new PDType1Font(Standard14Fonts.FontName.HELVETICA_OBLIQUE);
    static final Color VERDE = new Color(0, 121, 107);
    static final Color VERDE_CLARO = new Color(230, 247, 244);
    static final Color GRIS = new Color(90, 105, 120);
    static final Color GRIS_CLARO = new Color(238, 242, 247);
    static final Color NEGRO = new Color(45, 55, 72);

    private PdfSupport() {
    }

    static PDImageXObject cargarImagen(PDDocument document, String recurso) throws IOException {
        try (InputStream in = PdfSupport.class.getResourceAsStream(recurso)) {
            if (in == null) return null;
            BufferedImage image = ImageIO.read(in);
            if (image == null) return null;
            return LosslessFactory.createFromImage(document, image);
        }
    }

    static void texto(PDPageContentStream cs, String texto, float x, float y,
                      PDFont fuente, float tamano, Color color) throws IOException {
        if (texto == null) texto = "";
        cs.beginText();
        cs.setFont(fuente, tamano);
        cs.setNonStrokingColor(color);
        cs.newLineAtOffset(x, y);
        cs.showText(limpiar(texto));
        cs.endText();
    }

    static void textoDerecha(PDPageContentStream cs, String texto, float xDerecha, float y,
                             PDFont fuente, float tamano, Color color) throws IOException {
        String limpio = limpiar(texto == null ? "" : texto);
        float ancho = fuente.getStringWidth(limpio) / 1000f * tamano;
        texto(cs, limpio, xDerecha - ancho, y, fuente, tamano, color);
    }

    static void textoCentrado(PDPageContentStream cs, String texto, float centroX, float y,
                              PDFont fuente, float tamano, Color color) throws IOException {
        String limpio = limpiar(texto == null ? "" : texto);
        float ancho = fuente.getStringWidth(limpio) / 1000f * tamano;
        texto(cs, limpio, centroX - ancho / 2, y, fuente, tamano, color);
    }

    static List<String> envolver(String texto, PDFont fuente, float tamano, float anchoMaximo) throws IOException {
        List<String> lineas = new ArrayList<>();
        if (texto == null || texto.isBlank()) {
            lineas.add("");
            return lineas;
        }
        String[] palabras = limpiar(texto).split("\\s+");
        StringBuilder linea = new StringBuilder();
        for (String palabra : palabras) {
            String candidata = linea.length() == 0 ? palabra : linea + " " + palabra;
            float ancho = fuente.getStringWidth(candidata) / 1000f * tamano;
            if (ancho <= anchoMaximo || linea.length() == 0) {
                linea.setLength(0);
                linea.append(candidata);
            } else {
                lineas.add(linea.toString());
                linea.setLength(0);
                linea.append(palabra);
            }
        }
        if (linea.length() > 0) lineas.add(linea.toString());
        return lineas;
    }

    static float parrafo(PDPageContentStream cs, String texto, float x, float y,
                         float anchoMaximo, PDFont fuente, float tamano,
                         float interlineado, Color color) throws IOException {
        for (String linea : envolver(texto, fuente, tamano, anchoMaximo)) {
            texto(cs, linea, x, y, fuente, tamano, color);
            y -= interlineado;
        }
        return y;
    }

    static void rectanguloRelleno(PDPageContentStream cs, float x, float y,
                                  float ancho, float alto, Color color) throws IOException {
        cs.setNonStrokingColor(color);
        cs.addRect(x, y, ancho, alto);
        cs.fill();
    }

    static void borde(PDPageContentStream cs, float x, float y, float ancho, float alto,
                      Color color, float grosor) throws IOException {
        cs.setStrokingColor(color);
        cs.setLineWidth(grosor);
        cs.addRect(x, y, ancho, alto);
        cs.stroke();
    }

    static void linea(PDPageContentStream cs, float x1, float y1, float x2, float y2,
                      Color color, float grosor) throws IOException {
        cs.setStrokingColor(color);
        cs.setLineWidth(grosor);
        cs.moveTo(x1, y1);
        cs.lineTo(x2, y2);
        cs.stroke();
    }

    static String limpiar(String texto) {
        if (texto == null) return "";
        return texto
                .replace("–", "-")
                .replace("—", "-")
                .replace("\u00A0", " ")
                .replace("\n", " ")
                .replace("\r", " ")
                .replace("✅", "")
                .replace("⚠", "");
    }

    static String cabeceraEmpresa() {
        return EmpresaConfig.RAZON_SOCIAL + " | RUC " + EmpresaConfig.RUC;
    }
}
