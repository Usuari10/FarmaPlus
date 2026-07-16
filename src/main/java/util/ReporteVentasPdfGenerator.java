package util;

import config.EmpresaConfig;
import model.Venta;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Reporte profesional de ventas en formato A4. */
public final class ReporteVentasPdfGenerator {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private ReporteVentasPdfGenerator() {
    }

    public static void generar(List<Venta> ventas, LocalDate fechaReporte, String usuario, File archivo) throws IOException {
        if (ventas == null || ventas.isEmpty()) throw new IllegalArgumentException("No hay ventas para exportar.");
        if (fechaReporte == null) fechaReporte = LocalDate.now();
        if (usuario == null || usuario.isBlank()) usuario = "Usuario del sistema";

        BigDecimal ingresos = BigDecimal.ZERO;
        int ventasPagadas = 0;
        int anuladas = 0;
        int productos = 0;
        for (Venta venta : ventas) {
            if ("anulado".equalsIgnoreCase(venta.getEstadoPago())) {
                anuladas++;
            } else {
                ventasPagadas++;
                if (venta.getTotalFinal() != null) ingresos = ingresos.add(venta.getTotalFinal());
            }
            if (venta.getDetalles() != null) {
                productos += venta.getDetalles().stream().mapToInt(d -> d.getCantidad()).sum();
            }
        }
        BigDecimal promedio = ventasPagadas == 0 ? BigDecimal.ZERO
                : ingresos.divide(BigDecimal.valueOf(ventasPagadas), 2, RoundingMode.HALF_UP);

        try (PDDocument document = new PDDocument()) {
            int porPagina = 22;
            int paginas = (int) Math.ceil(ventas.size() / (double) porPagina);
            for (int paginaIndex = 0; paginaIndex < paginas; paginaIndex++) {
                PDPage page = new PDPage(PDRectangle.A4);
                document.addPage(page);
                try (PDPageContentStream cs = new PDPageContentStream(document, page)) {
                    float y = cabecera(document, cs, fechaReporte, usuario, paginaIndex == 0);
                    if (paginaIndex == 0) {
                        y = resumen(cs, ingresos, ventasPagadas, anuladas, productos, promedio, y);
                    }
                    y = encabezadoTabla(cs, y);
                    int inicio = paginaIndex * porPagina;
                    int fin = Math.min(inicio + porPagina, ventas.size());
                    for (int i = inicio; i < fin; i++) {
                        y = fila(cs, ventas.get(i), y);
                    }
                    pie(cs, paginaIndex + 1, paginas);
                }
            }
            File parent = archivo.getAbsoluteFile().getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                throw new IOException("No se pudo crear la carpeta: " + parent);
            }
            document.save(archivo);
        }
    }

    private static float cabecera(PDDocument doc, PDPageContentStream cs, LocalDate fecha,
                                  String usuario, boolean principal) throws IOException {
        PDImageXObject logo = PdfSupport.cargarImagen(doc, EmpresaConfig.LOGO_RECURSO);
        if (logo != null) cs.drawImage(logo, 38, 730, 98, 90);
        PdfSupport.texto(cs, EmpresaConfig.RAZON_SOCIAL, 148, 795, PdfSupport.BOLD, 16, PdfSupport.VERDE);
        PdfSupport.texto(cs, "RUC " + EmpresaConfig.RUC + " | " + EmpresaConfig.ACTIVIDAD,
                148, 776, PdfSupport.REGULAR, 8.5f, PdfSupport.GRIS);
        PdfSupport.texto(cs, EmpresaConfig.direccionCompleta(), 148, 760,
                PdfSupport.REGULAR, 8.5f, PdfSupport.NEGRO);
        PdfSupport.texto(cs, EmpresaConfig.TELEFONO + " | " + EmpresaConfig.CORREO,
                148, 744, PdfSupport.REGULAR, 8.5f, PdfSupport.NEGRO);

        PdfSupport.textoDerecha(cs, "REPORTE DE VENTAS", 555, 797, PdfSupport.BOLD, 17, PdfSupport.NEGRO);
        PdfSupport.textoDerecha(cs, "Fecha evaluada: " + fecha.format(FECHA), 555, 776,
                PdfSupport.REGULAR, 9, PdfSupport.NEGRO);
        PdfSupport.textoDerecha(cs, "Generado: " + LocalDateTime.now().format(FECHA_HORA), 555, 760,
                PdfSupport.REGULAR, 8, PdfSupport.GRIS);
        PdfSupport.textoDerecha(cs, "Usuario: " + usuario, 555, 744,
                PdfSupport.REGULAR, 8, PdfSupport.GRIS);
        PdfSupport.linea(cs, 38, 722, 555, 722, PdfSupport.VERDE, 1.2f);
        return principal ? 704 : 700;
    }

    private static float resumen(PDPageContentStream cs, BigDecimal ingresos, int ventas,
                                 int anuladas, int productos, BigDecimal promedio, float y) throws IOException {
        float ancho = 118;
        float alto = 58;
        tarjeta(cs, 38, y - alto, ancho, alto, "INGRESOS", "S/ " + dinero(ingresos));
        tarjeta(cs, 169, y - alto, ancho, alto, "VENTAS PAGADAS", String.valueOf(ventas));
        tarjeta(cs, 300, y - alto, ancho, alto, "PRODUCTOS", String.valueOf(productos));
        tarjeta(cs, 431, y - alto, 124, alto, "TICKET PROMEDIO", "S/ " + dinero(promedio));
        PdfSupport.texto(cs, "Ventas anuladas: " + anuladas, 38, y - alto - 17,
                PdfSupport.ITALIC, 8, new Color(197, 48, 48));
        return y - alto - 36;
    }

    private static void tarjeta(PDPageContentStream cs, float x, float y, float ancho, float alto,
                                String titulo, String valor) throws IOException {
        PdfSupport.rectanguloRelleno(cs, x, y, ancho, alto, PdfSupport.VERDE_CLARO);
        PdfSupport.borde(cs, x, y, ancho, alto, new Color(178, 223, 216), 0.7f);
        PdfSupport.texto(cs, titulo, x + 10, y + 39, PdfSupport.BOLD, 7.5f, PdfSupport.GRIS);
        PdfSupport.texto(cs, valor, x + 10, y + 16, PdfSupport.BOLD, 14, PdfSupport.VERDE);
    }

    private static float encabezadoTabla(PDPageContentStream cs, float y) throws IOException {
        PdfSupport.rectanguloRelleno(cs, 38, y - 22, 517, 22, PdfSupport.VERDE);
        PdfSupport.texto(cs, "COMPROBANTE", 45, y - 15, PdfSupport.BOLD, 7.5f, Color.WHITE);
        PdfSupport.texto(cs, "FECHA", 135, y - 15, PdfSupport.BOLD, 7.5f, Color.WHITE);
        PdfSupport.texto(cs, "CLIENTE", 215, y - 15, PdfSupport.BOLD, 7.5f, Color.WHITE);
        PdfSupport.texto(cs, "TIPO", 375, y - 15, PdfSupport.BOLD, 7.5f, Color.WHITE);
        PdfSupport.texto(cs, "ESTADO", 425, y - 15, PdfSupport.BOLD, 7.5f, Color.WHITE);
        PdfSupport.textoDerecha(cs, "TOTAL", 548, y - 15, PdfSupport.BOLD, 7.5f, Color.WHITE);
        return y - 24;
    }

    private static float fila(PDPageContentStream cs, Venta venta, float y) throws IOException {
        float alto = 23;
        if ("anulado".equalsIgnoreCase(venta.getEstadoPago())) {
            PdfSupport.rectanguloRelleno(cs, 38, y - alto, 517, alto, new Color(255, 245, 245));
        }
        PdfSupport.linea(cs, 38, y - alto, 555, y - alto, new Color(226, 232, 240), 0.45f);
        PdfSupport.texto(cs, venta.getNumeroDocumento(), 45, y - 15, PdfSupport.REGULAR, 7.5f, PdfSupport.NEGRO);
        String fecha = venta.getFechaEmision() == null ? "" : venta.getFechaEmision().format(DateTimeFormatter.ofPattern("dd/MM HH:mm"));
        PdfSupport.texto(cs, fecha, 135, y - 15, PdfSupport.REGULAR, 7.5f, PdfSupport.NEGRO);
        String cliente = venta.getClienteNombre() == null ? "Consumidor Final" : venta.getClienteNombre();
        if (cliente.length() > 28) cliente = cliente.substring(0, 25) + "...";
        PdfSupport.texto(cs, cliente, 215, y - 15, PdfSupport.REGULAR, 7.5f, PdfSupport.NEGRO);
        PdfSupport.texto(cs, "factura".equalsIgnoreCase(venta.getTipoDocumento()) ? "Factura" : "Boleta",
                375, y - 15, PdfSupport.REGULAR, 7.5f, PdfSupport.NEGRO);
        PdfSupport.texto(cs, venta.getEstadoPago() == null ? "" : venta.getEstadoPago(),
                425, y - 15, PdfSupport.REGULAR, 7.5f,
                "anulado".equalsIgnoreCase(venta.getEstadoPago()) ? new Color(197, 48, 48) : PdfSupport.NEGRO);
        PdfSupport.textoDerecha(cs, "S/ " + dinero(venta.getTotalFinal()), 548, y - 15,
                PdfSupport.BOLD, 7.5f, PdfSupport.NEGRO);
        return y - alto;
    }

    private static void pie(PDPageContentStream cs, int pagina, int paginas) throws IOException {
        PdfSupport.linea(cs, 38, 43, 555, 43, new Color(203, 213, 224), 0.5f);
        PdfSupport.texto(cs, EmpresaConfig.LEYENDA_ACADEMICA, 38, 28,
                PdfSupport.BOLD, 6.5f, new Color(197, 48, 48));
        PdfSupport.textoDerecha(cs, "Página " + pagina + " de " + paginas, 555, 28,
                PdfSupport.REGULAR, 7, PdfSupport.GRIS);
    }

    private static String dinero(BigDecimal valor) {
        if (valor == null) valor = BigDecimal.ZERO;
        return valor.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
