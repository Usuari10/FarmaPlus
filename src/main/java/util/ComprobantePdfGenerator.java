package util;

import com.google.zxing.WriterException;
import config.EmpresaConfig;
import model.DetalleVenta;
import model.Venta;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Genera representaciones PDF académicas de boletas y facturas. */
public final class ComprobantePdfGenerator {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final DateTimeFormatter FECHA_QR = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private ComprobantePdfGenerator() {
    }

    public static void generarA4(Venta venta, File archivo) throws IOException {
        validar(venta, archivo);
        try (PDDocument document = new PDDocument()) {
            List<DetalleVenta> detalles = venta.getDetalles();
            int porPagina = 18;
            int paginas = Math.max(1, (int) Math.ceil(detalles.size() / (double) porPagina));

            for (int paginaIndex = 0; paginaIndex < paginas; paginaIndex++) {
                PDPage page = new PDPage(PDRectangle.A4);
                document.addPage(page);
                try (PDPageContentStream cs = new PDPageContentStream(document, page)) {
                    float y = dibujarCabeceraA4(document, cs, venta);
                    y = dibujarClienteA4(cs, venta, y);
                    y = dibujarEncabezadoTablaA4(cs, y);

                    int inicio = paginaIndex * porPagina;
                    int fin = Math.min(inicio + porPagina, detalles.size());
                    for (int i = inicio; i < fin; i++) {
                        y = dibujarDetalleA4(cs, detalles.get(i), i + 1, y);
                    }

                    if (paginaIndex == paginas - 1) {
                        dibujarTotalesA4(document, cs, venta, y - 10);
                    } else {
                        PdfSupport.textoDerecha(cs, "Continúa en la página siguiente", 555, 55,
                                PdfSupport.ITALIC, 8, PdfSupport.GRIS);
                    }
                    dibujarPiePagina(cs, paginaIndex + 1, paginas);
                }
            }
            crearDirectorio(archivo);
            document.save(archivo);
        }
    }

    public static void generarTicket80mm(Venta venta, File archivo) throws IOException {
        validar(venta, archivo);
        float ancho = 226.77f;
        float alto = Math.max(520f, 400f + venta.getDetalles().size() * 34f);
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(new PDRectangle(ancho, alto));
            document.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(document, page)) {
                float centro = ancho / 2f;
                float y = alto - 25;
                PDImageXObject logo = PdfSupport.cargarImagen(document, EmpresaConfig.ISOTIPO_RECURSO);
                if (logo != null) {
                    float lw = 62;
                    float lh = 58;
                    cs.drawImage(logo, centro - lw / 2, y - lh, lw, lh);
                    y -= 66;
                }

                PdfSupport.textoCentrado(cs, EmpresaConfig.RAZON_SOCIAL, centro, y, PdfSupport.BOLD, 11, PdfSupport.VERDE);
                y -= 14;
                PdfSupport.textoCentrado(cs, "RUC: " + EmpresaConfig.RUC, centro, y, PdfSupport.REGULAR, 8, PdfSupport.NEGRO);
                y -= 12;
                y = textoCentradoMultilinea(cs, EmpresaConfig.direccionCompleta(), centro, y, ancho - 24, 7);
                PdfSupport.textoCentrado(cs, "Tel. " + EmpresaConfig.TELEFONO, centro, y, PdfSupport.REGULAR, 7, PdfSupport.GRIS);
                y -= 15;

                PdfSupport.linea(cs, 12, y, ancho - 12, y, PdfSupport.NEGRO, 0.6f);
                y -= 16;
                PdfSupport.textoCentrado(cs, titulo(venta).toUpperCase(), centro, y, PdfSupport.BOLD, 10, PdfSupport.NEGRO);
                y -= 14;
                PdfSupport.textoCentrado(cs, venta.getNumeroDocumento(), centro, y, PdfSupport.BOLD, 11, PdfSupport.VERDE);
                y -= 18;

                LocalDateTime fecha = fecha(venta);
                PdfSupport.texto(cs, "Fecha: " + fecha.format(FECHA), 12, y, PdfSupport.REGULAR, 7.5f, PdfSupport.NEGRO);
                y -= 12;
                PdfSupport.texto(cs, "Cliente: " + cliente(venta), 12, y, PdfSupport.REGULAR, 7.5f, PdfSupport.NEGRO);
                y -= 12;
                PdfSupport.texto(cs, "Documento: " + documentoCliente(venta), 12, y, PdfSupport.REGULAR, 7.5f, PdfSupport.NEGRO);
                y -= 12;
                PdfSupport.texto(cs, "Pago: " + valor(venta.getMetodoPago(), "Efectivo"), 12, y, PdfSupport.REGULAR, 7.5f, PdfSupport.NEGRO);
                y -= 14;
                PdfSupport.linea(cs, 12, y, ancho - 12, y, PdfSupport.NEGRO, 0.5f);
                y -= 12;

                PdfSupport.texto(cs, "PRODUCTO", 12, y, PdfSupport.BOLD, 7, PdfSupport.NEGRO);
                PdfSupport.textoDerecha(cs, "IMPORTE", ancho - 12, y, PdfSupport.BOLD, 7, PdfSupport.NEGRO);
                y -= 12;

                for (DetalleVenta d : venta.getDetalles()) {
                    List<String> lineas = PdfSupport.envolver(valor(d.getMedicamentoNombre(), "Producto"), PdfSupport.REGULAR, 7, 135);
                    for (String linea : lineas) {
                        PdfSupport.texto(cs, linea, 12, y, PdfSupport.REGULAR, 7, PdfSupport.NEGRO);
                        y -= 9;
                    }
                    PdfSupport.texto(cs, d.getCantidad() + " x S/ " + dinero(d.getPrecioUnitario()), 17, y,
                            PdfSupport.REGULAR, 7, PdfSupport.GRIS);
                    PdfSupport.textoDerecha(cs, "S/ " + dinero(d.getSubtotal()), ancho - 12, y,
                            PdfSupport.BOLD, 7, PdfSupport.NEGRO);
                    y -= 14;
                }

                PdfSupport.linea(cs, 12, y, ancho - 12, y, PdfSupport.NEGRO, 0.5f);
                y -= 13;
                y = totalTicket(cs, "OP. GRAVADA", venta.getSubtotal(), ancho, y, false);
                y = totalTicket(cs, "IGV (10%)", venta.getIgv(), ancho, y, false);
                y = totalTicket(cs, "DESCUENTO", venta.getDescuento(), ancho, y, false);
                y = totalTicket(cs, "TOTAL", venta.getTotalFinal(), ancho, y, true);
                y -= 3;
                y = textoCentradoMultilinea(cs, "SON: " + NumeroALetras.importe(venta.getTotalFinal()), centro, y, ancho - 24, 7);

                BufferedImage qr = generarQr(venta);
                if (qr != null) {
                    PDImageXObject qrImg = LosslessFactory.createFromImage(document, qr);
                    cs.drawImage(qrImg, centro - 38, y - 78, 76, 76);
                    y -= 84;
                }

                PdfSupport.textoCentrado(cs, "Gracias por su compra", centro, y, PdfSupport.BOLD, 8, PdfSupport.VERDE);
                y -= 12;
                y = textoCentradoMultilinea(cs, EmpresaConfig.LEYENDA_ACADEMICA, centro, y, ancho - 20, 6.5f);
                PdfSupport.textoCentrado(cs, "Modo interno / Beta académico UBL 2.1", centro, y - 3,
                        PdfSupport.ITALIC, 6.5f, PdfSupport.GRIS);
            }
            crearDirectorio(archivo);
            document.save(archivo);
        }
    }

    private static float dibujarCabeceraA4(PDDocument doc, PDPageContentStream cs, Venta venta) throws IOException {
        float y = 800;
        PDImageXObject logo = PdfSupport.cargarImagen(doc, EmpresaConfig.LOGO_RECURSO);
        if (logo != null) cs.drawImage(logo, 38, 707, 115, 106);

        PdfSupport.texto(cs, EmpresaConfig.RAZON_SOCIAL, 165, 785, PdfSupport.BOLD, 16, PdfSupport.VERDE);
        PdfSupport.texto(cs, EmpresaConfig.ACTIVIDAD, 165, 766, PdfSupport.REGULAR, 9, PdfSupport.GRIS);
        PdfSupport.texto(cs, EmpresaConfig.direccionCompleta(), 165, 748, PdfSupport.REGULAR, 8.5f, PdfSupport.NEGRO);
        PdfSupport.texto(cs, "Teléfono: " + EmpresaConfig.TELEFONO + " | " + EmpresaConfig.CORREO,
                165, 733, PdfSupport.REGULAR, 8.5f, PdfSupport.NEGRO);

        PdfSupport.borde(cs, 395, 710, 160, 100, PdfSupport.VERDE, 1.4f);
        PdfSupport.rectanguloRelleno(cs, 395, 780, 160, 30, PdfSupport.VERDE);
        PdfSupport.textoCentrado(cs, "RUC " + EmpresaConfig.RUC, 475, 790, PdfSupport.BOLD, 11, Color.WHITE);
        PdfSupport.textoCentrado(cs, titulo(venta).toUpperCase(), 475, 754, PdfSupport.BOLD, 12, PdfSupport.NEGRO);
        PdfSupport.textoCentrado(cs, venta.getNumeroDocumento(), 475, 729, PdfSupport.BOLD, 13, PdfSupport.VERDE);
        PdfSupport.linea(cs, 38, 698, 555, 698, PdfSupport.VERDE, 1.2f);
        return y - 122;
    }

    private static float dibujarClienteA4(PDPageContentStream cs, Venta venta, float y) throws IOException {
        float alto = 78;
        PdfSupport.rectanguloRelleno(cs, 38, y - alto, 517, alto, PdfSupport.GRIS_CLARO);
        PdfSupport.borde(cs, 38, y - alto, 517, alto, new Color(203, 213, 224), 0.7f);
        LocalDateTime fecha = fecha(venta);
        PdfSupport.texto(cs, "Fecha de emisión:", 50, y - 19, PdfSupport.BOLD, 8.5f, PdfSupport.GRIS);
        PdfSupport.texto(cs, fecha.format(FECHA), 145, y - 19, PdfSupport.REGULAR, 8.5f, PdfSupport.NEGRO);
        PdfSupport.texto(cs, "Cliente:", 50, y - 38, PdfSupport.BOLD, 8.5f, PdfSupport.GRIS);
        PdfSupport.texto(cs, cliente(venta), 145, y - 38, PdfSupport.REGULAR, 8.5f, PdfSupport.NEGRO);
        PdfSupport.texto(cs, "Documento:", 50, y - 57, PdfSupport.BOLD, 8.5f, PdfSupport.GRIS);
        PdfSupport.texto(cs, documentoCliente(venta), 145, y - 57, PdfSupport.REGULAR, 8.5f, PdfSupport.NEGRO);
        PdfSupport.texto(cs, "Método de pago:", 340, y - 19, PdfSupport.BOLD, 8.5f, PdfSupport.GRIS);
        PdfSupport.texto(cs, valor(venta.getMetodoPago(), "Efectivo"), 435, y - 19, PdfSupport.REGULAR, 8.5f, PdfSupport.NEGRO);
        PdfSupport.texto(cs, "Vendedor:", 340, y - 38, PdfSupport.BOLD, 8.5f, PdfSupport.GRIS);
        PdfSupport.texto(cs, valor(venta.getVendedorNombre(), "Usuario del sistema"), 435, y - 38, PdfSupport.REGULAR, 8.5f, PdfSupport.NEGRO);
        PdfSupport.texto(cs, "Moneda:", 340, y - 57, PdfSupport.BOLD, 8.5f, PdfSupport.GRIS);
        PdfSupport.texto(cs, "Soles (PEN)", 435, y - 57, PdfSupport.REGULAR, 8.5f, PdfSupport.NEGRO);
        return y - alto - 18;
    }

    private static float dibujarEncabezadoTablaA4(PDPageContentStream cs, float y) throws IOException {
        PdfSupport.rectanguloRelleno(cs, 38, y - 20, 517, 20, PdfSupport.VERDE);
        PdfSupport.texto(cs, "N°", 45, y - 14, PdfSupport.BOLD, 8, Color.WHITE);
        PdfSupport.texto(cs, "DESCRIPCIÓN", 75, y - 14, PdfSupport.BOLD, 8, Color.WHITE);
        PdfSupport.textoDerecha(cs, "CANT.", 392, y - 14, PdfSupport.BOLD, 8, Color.WHITE);
        PdfSupport.textoDerecha(cs, "P. UNIT.", 470, y - 14, PdfSupport.BOLD, 8, Color.WHITE);
        PdfSupport.textoDerecha(cs, "IMPORTE", 545, y - 14, PdfSupport.BOLD, 8, Color.WHITE);
        return y - 22;
    }

    private static float dibujarDetalleA4(PDPageContentStream cs, DetalleVenta d, int numero, float y) throws IOException {
        float alto = 23;
        PdfSupport.linea(cs, 38, y - alto, 555, y - alto, new Color(226, 232, 240), 0.45f);
        PdfSupport.texto(cs, String.valueOf(numero), 45, y - 15, PdfSupport.REGULAR, 8, PdfSupport.NEGRO);
        String nombre = valor(d.getMedicamentoNombre(), "Producto");
        if (nombre.length() > 52) nombre = nombre.substring(0, 49) + "...";
        PdfSupport.texto(cs, nombre, 75, y - 15, PdfSupport.REGULAR, 8, PdfSupport.NEGRO);
        PdfSupport.textoDerecha(cs, String.valueOf(d.getCantidad()), 392, y - 15, PdfSupport.REGULAR, 8, PdfSupport.NEGRO);
        PdfSupport.textoDerecha(cs, "S/ " + dinero(d.getPrecioUnitario()), 470, y - 15, PdfSupport.REGULAR, 8, PdfSupport.NEGRO);
        PdfSupport.textoDerecha(cs, "S/ " + dinero(d.getSubtotal()), 545, y - 15, PdfSupport.BOLD, 8, PdfSupport.NEGRO);
        return y - alto;
    }

    private static void dibujarTotalesA4(PDDocument document, PDPageContentStream cs, Venta venta, float y) throws IOException {
        float bloqueY = Math.max(150, y - 110);
        PdfSupport.parrafo(cs, "SON: " + NumeroALetras.importe(venta.getTotalFinal()), 38, bloqueY + 90,
                315, PdfSupport.BOLD, 8.5f, 11, PdfSupport.NEGRO);
        PdfSupport.texto(cs, EmpresaConfig.LEYENDA_ACADEMICA, 38, bloqueY + 35,
                PdfSupport.BOLD, 7, new Color(197, 48, 48));
        PdfSupport.texto(cs, "Representación impresa generada por FarmaPlus - Modo interno / Beta académico.",
                38, bloqueY + 20, PdfSupport.ITALIC, 7, PdfSupport.GRIS);

        float tx = 370;
        float ty = bloqueY + 102;
        PdfSupport.rectanguloRelleno(cs, tx, ty - 96, 185, 96, PdfSupport.GRIS_CLARO);
        totalA4(cs, "OP. GRAVADA", venta.getSubtotal(), tx, ty - 18, false);
        totalA4(cs, "IGV (10%)", venta.getIgv(), tx, ty - 38, false);
        totalA4(cs, "DESCUENTO", venta.getDescuento(), tx, ty - 58, false);
        totalA4(cs, "TOTAL", venta.getTotalFinal(), tx, ty - 82, true);

        BufferedImage qr = generarQr(venta);
        if (qr != null) {
            PDImageXObject qrImg = LosslessFactory.createFromImage(document, qr);
            cs.drawImage(qrImg, 270, bloqueY - 5, 76, 76);
        }
    }

    private static void totalA4(PDPageContentStream cs, String etiqueta, BigDecimal valor,
                                float x, float y, boolean total) throws IOException {
        PdfSupport.texto(cs, etiqueta, x + 8, y, total ? PdfSupport.BOLD : PdfSupport.REGULAR,
                total ? 10 : 8.5f, total ? PdfSupport.VERDE : PdfSupport.GRIS);
        PdfSupport.textoDerecha(cs, "S/ " + dinero(valor), x + 177, y,
                total ? PdfSupport.BOLD : PdfSupport.REGULAR, total ? 11 : 8.5f,
                total ? PdfSupport.VERDE : PdfSupport.NEGRO);
    }

    private static float totalTicket(PDPageContentStream cs, String etiqueta, BigDecimal valor,
                                     float ancho, float y, boolean total) throws IOException {
        PdfSupport.texto(cs, etiqueta, 45, y, total ? PdfSupport.BOLD : PdfSupport.REGULAR,
                total ? 9 : 7.5f, total ? PdfSupport.VERDE : PdfSupport.NEGRO);
        PdfSupport.textoDerecha(cs, "S/ " + dinero(valor), ancho - 12, y,
                total ? PdfSupport.BOLD : PdfSupport.REGULAR, total ? 10 : 7.5f,
                total ? PdfSupport.VERDE : PdfSupport.NEGRO);
        return y - (total ? 17 : 12);
    }

    private static float textoCentradoMultilinea(PDPageContentStream cs, String texto, float centro,
                                                  float y, float ancho, float tamano) throws IOException {
        for (String linea : PdfSupport.envolver(texto, PdfSupport.REGULAR, tamano, ancho)) {
            PdfSupport.textoCentrado(cs, linea, centro, y, PdfSupport.REGULAR, tamano, PdfSupport.GRIS);
            y -= tamano + 2;
        }
        return y;
    }

    private static void dibujarPiePagina(PDPageContentStream cs, int pagina, int paginas) throws IOException {
        PdfSupport.linea(cs, 38, 40, 555, 40, new Color(203, 213, 224), 0.5f);
        PdfSupport.texto(cs, "Farma Plus | " + EmpresaConfig.CORREO, 38, 26,
                PdfSupport.REGULAR, 7, PdfSupport.GRIS);
        PdfSupport.textoDerecha(cs, "Página " + pagina + " de " + paginas, 555, 26,
                PdfSupport.REGULAR, 7, PdfSupport.GRIS);
    }

    private static BufferedImage generarQr(Venta venta) {
        String tipo = "factura".equalsIgnoreCase(venta.getTipoDocumento()) ? "01" : "03";
        String contenido = String.join("|",
                EmpresaConfig.RUC,
                tipo,
                valor(venta.getSerie(), ""),
                String.valueOf(venta.getCorrelativo()),
                dinero(venta.getIgv()),
                dinero(venta.getTotalFinal()),
                fecha(venta).format(FECHA_QR),
                documentoCliente(venta),
                "ACADEMICO");
        try {
            return QrGenerator.generar(contenido, 220, 220);
        } catch (WriterException e) {
            return null;
        }
    }

    private static String titulo(Venta venta) {
        return "factura".equalsIgnoreCase(venta.getTipoDocumento()) ? "Factura de Venta" : "Boleta de Venta";
    }

    private static String cliente(Venta venta) {
        if ("factura".equalsIgnoreCase(venta.getTipoDocumento()) && venta.getRazonSocial() != null && !venta.getRazonSocial().isBlank()) {
            return venta.getRazonSocial();
        }
        return valor(venta.getClienteNombre(), "Consumidor Final");
    }

    private static String documentoCliente(Venta venta) {
        if ("factura".equalsIgnoreCase(venta.getTipoDocumento())) return valor(venta.getRucCliente(), "Sin RUC");
        return valor(venta.getClienteDocumento(), "Sin documento");
    }

    private static LocalDateTime fecha(Venta venta) {
        if (venta.getFechaEmision() != null) return venta.getFechaEmision();
        if (venta.getFechaPedido() != null) return venta.getFechaPedido();
        return LocalDateTime.now();
    }

    private static String dinero(BigDecimal valor) {
        if (valor == null) valor = BigDecimal.ZERO;
        return valor.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String valor(String texto, String defecto) {
        return texto == null || texto.isBlank() ? defecto : texto;
    }

    private static void validar(Venta venta, File archivo) {
        if (venta == null) throw new IllegalArgumentException("La venta es obligatoria.");
        if (archivo == null) throw new IllegalArgumentException("El archivo de salida es obligatorio.");
        if (venta.getDetalles() == null) throw new IllegalArgumentException("La venta no contiene detalles.");
    }

    private static void crearDirectorio(File archivo) throws IOException {
        File parent = archivo.getAbsoluteFile().getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("No se pudo crear la carpeta: " + parent);
        }
    }
}
