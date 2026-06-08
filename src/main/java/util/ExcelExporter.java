package util;

import model.Venta;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Genera un archivo Excel (.xlsx) con el reporte de ventas usando Apache POI.
 * Uso: ExcelExporter.exportarVentas(lista, fecha, archivoDestino)
 */
public class ExcelExporter {

    private static final Logger log = LoggerFactory.getLogger(ExcelExporter.class);

    private ExcelExporter() {}

    public static void exportarVentas(List<Venta> ventas, LocalDate fecha, File destino)
            throws IOException {

        log.info("Iniciando exportación Excel — {} ventas, fecha {}", ventas.size(), fecha);

        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            XSSFSheet sheet = wb.createSheet("Reporte de Ventas");

            // Anchos de columna
            int[] anchos = {18, 22, 10, 30, 14, 12, 14, 14, 12};
            for (int i = 0; i < anchos.length; i++) sheet.setColumnWidth(i, anchos[i] * 256);

            // Estilos
            XSSFCellStyle estTitulo    = estiloTitulo(wb);
            XSSFCellStyle estSub       = estiloSubtitulo(wb);
            XSSFCellStyle estHeader    = estiloHeader(wb);
            XSSFCellStyle estNormal    = estiloNormal(wb, false, false);
            XSSFCellStyle estPar       = estiloNormal(wb, true,  false);
            XSSFCellStyle estMoney     = estiloMoneda(wb, false, false);
            XSSFCellStyle estMoneyPar  = estiloMoneda(wb, true,  false);
            XSSFCellStyle estAnulado   = estiloNormal(wb, false, true);
            XSSFCellStyle estAnuladoMn = estiloMoneda(wb, false, true);
            XSSFCellStyle estTotales   = estiloTotales(wb);

            int fila = 0;

            // ── Fila 0: Título ────────────────────────────────────────
            XSSFRow rowTit = sheet.createRow(fila++);
            rowTit.setHeightInPoints(30);
            XSSFCell cTit = rowTit.createCell(0);
            cTit.setCellValue("FarmaPlus — Reporte de Ventas");
            cTit.setCellStyle(estTitulo);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 8));

            // ── Fila 1: Subtítulo ─────────────────────────────────────
            XSSFRow rowSub = sheet.createRow(fila++);
            rowSub.setHeightInPoints(18);
            XSSFCell cSub = rowSub.createCell(0);
            DateTimeFormatter fmt   = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            DateTimeFormatter fmtDT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            cSub.setCellValue("Fecha del reporte: " + fecha.format(fmt)
                    + "     Generado: " + LocalDateTime.now().format(fmtDT));
            cSub.setCellStyle(estSub);
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 8));

            // ── Fila 2: Espacio ───────────────────────────────────────
            sheet.createRow(fila++);

            // ── Fila 3: Encabezados ───────────────────────────────────
            XSSFRow rowH = sheet.createRow(fila++);
            rowH.setHeightInPoints(22);
            String[] headers = {
                    "Folio", "Fecha y Hora", "Serie", "Cliente",
                    "Subtotal (S/)", "IGV (S/)", "Descuento (S/)", "Total (S/)", "Estado"
            };
            for (int i = 0; i < headers.length; i++) {
                XSSFCell c = rowH.createCell(i);
                c.setCellValue(headers[i]);
                c.setCellStyle(estHeader);
            }

            // ── Filas de datos ────────────────────────────────────────
            int filaInicio = fila;
            DateTimeFormatter fmtF = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

            for (int i = 0; i < ventas.size(); i++) {
                Venta v = ventas.get(i);
                boolean anulado = "anulado".equalsIgnoreCase(v.getEstadoPago());
                boolean par     = (i % 2 == 0);

                XSSFCellStyle csT = anulado ? estAnulado   : (par ? estNormal  : estPar);
                XSSFCellStyle csM = anulado ? estAnuladoMn : (par ? estMoney   : estMoneyPar);

                XSSFRow row = sheet.createRow(fila++);
                row.setHeightInPoints(17);

                celda(row, 0, v.getNumeroDocumento(), csT);

                String fechaStr = "";
                if (v.getFechaTexto() != null)       fechaStr = v.getFechaTexto();
                else if (v.getFechaEmision() != null) fechaStr = v.getFechaEmision().format(fmtF);
                celda(row, 1, fechaStr, csT);

                celda(row, 2, v.getSerie()       != null ? v.getSerie()            : "",                  csT);
                celda(row, 3, v.getClienteNombre()!= null ? v.getClienteNombre()   : "Consumidor Final",  csT);
                celdaNum(row, 4, v.getSubtotal()  != null ? v.getSubtotal().doubleValue()  : 0.0, csM);
                celdaNum(row, 5, v.getIgv()       != null ? v.getIgv().doubleValue()       : 0.0, csM);
                celdaNum(row, 6, v.getDescuento() != null ? v.getDescuento().doubleValue() : 0.0, csM);
                celdaNum(row, 7, v.getTotalFinal()!= null ? v.getTotalFinal().doubleValue(): 0.0, csM);
                celda(row, 8, v.getEstadoPago()  != null ? v.getEstadoPago()   : "", csT);
            }

            // ── Fila de totales ───────────────────────────────────────
            if (!ventas.isEmpty()) {
                XSSFRow rowTot = sheet.createRow(fila);
                rowTot.setHeightInPoints(20);
                XSSFCell cLabel = rowTot.createCell(0);
                cLabel.setCellValue("TOTALES");
                cLabel.setCellStyle(estTotales);
                sheet.addMergedRegion(new CellRangeAddress(fila, fila, 0, 3));
                for (int k = 1; k <= 3; k++) rowTot.createCell(k).setCellStyle(estTotales);

                String[] letras = {"E", "F", "G", "H"};
                int[]    cols   = {4, 5, 6, 7};
                for (int k = 0; k < letras.length; k++) {
                    XSSFCell cTot = rowTot.createCell(cols[k]);
                    cTot.setCellFormula(letras[k] + (filaInicio + 1) + ":" + letras[k] + fila);
                    cTot.setCellStyle(estTotales);
                }
                rowTot.createCell(8).setCellStyle(estTotales);
            }

            sheet.createFreezePane(0, 4);

            try (FileOutputStream fos = new FileOutputStream(destino)) { wb.write(fos); }
            log.info("Excel generado exitosamente en: {}", destino.getAbsolutePath());
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────

    private static void celda(XSSFRow row, int col, String val, XSSFCellStyle st) {
        XSSFCell c = row.createCell(col);
        c.setCellValue(val != null ? val : "");
        c.setCellStyle(st);
    }

    private static void celdaNum(XSSFRow row, int col, double val, XSSFCellStyle st) {
        XSSFCell c = row.createCell(col);
        c.setCellValue(val);
        c.setCellStyle(st);
    }

    // ─────────────────────────────────────────────────────────────
    // Colores corporativos
    // ─────────────────────────────────────────────────────────────

    private static XSSFColor verde(XSSFWorkbook wb) {
        return new XSSFColor(new byte[]{0x00, (byte)0x79, (byte)0x6B},
                wb.getStylesSource().getIndexedColors());
    }
    private static XSSFColor verdeClaro(XSSFWorkbook wb) {
        return new XSSFColor(new byte[]{(byte)0xE0, (byte)0xF2, (byte)0xF1},
                wb.getStylesSource().getIndexedColors());
    }
    private static XSSFColor grisAlter(XSSFWorkbook wb) {
        return new XSSFColor(new byte[]{(byte)0xF5, (byte)0xFA, (byte)0xFA},
                wb.getStylesSource().getIndexedColors());
    }
    private static XSSFColor rojoFondo(XSSFWorkbook wb) {
        return new XSSFColor(new byte[]{(byte)0xFE, (byte)0xD7, (byte)0xD7},
                wb.getStylesSource().getIndexedColors());
    }
    private static XSSFColor rojoTexto(XSSFWorkbook wb) {
        return new XSSFColor(new byte[]{(byte)0xC5, 0x30, 0x30},
                wb.getStylesSource().getIndexedColors());
    }
    private static XSSFColor blanco(XSSFWorkbook wb) {
        return new XSSFColor(new byte[]{(byte)0xFF, (byte)0xFF, (byte)0xFF},
                wb.getStylesSource().getIndexedColors());
    }

    // ─────────────────────────────────────────────────────────────
    // Fábrica de estilos
    // ─────────────────────────────────────────────────────────────

    private static XSSFCellStyle estiloTitulo(XSSFWorkbook wb) {
        XSSFCellStyle cs = wb.createCellStyle();
        XSSFFont f = wb.createFont();
        f.setBold(true); f.setFontHeightInPoints((short)15); f.setColor(blanco(wb));
        cs.setFont(f);
        cs.setAlignment(HorizontalAlignment.LEFT);
        cs.setVerticalAlignment(VerticalAlignment.CENTER);
        cs.setFillForegroundColor(verde(wb));
        cs.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        cs.setBorderBottom(BorderStyle.THIN);
        return cs;
    }

    private static XSSFCellStyle estiloSubtitulo(XSSFWorkbook wb) {
        XSSFCellStyle cs = wb.createCellStyle();
        XSSFFont f = wb.createFont();
        f.setFontHeightInPoints((short)10); f.setItalic(true);
        cs.setFont(f);
        cs.setAlignment(HorizontalAlignment.LEFT);
        cs.setVerticalAlignment(VerticalAlignment.CENTER);
        cs.setFillForegroundColor(verdeClaro(wb));
        cs.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return cs;
    }

    private static XSSFCellStyle estiloHeader(XSSFWorkbook wb) {
        XSSFCellStyle cs = wb.createCellStyle();
        XSSFFont f = wb.createFont();
        f.setBold(true); f.setFontHeightInPoints((short)11); f.setColor(blanco(wb));
        cs.setFont(f);
        cs.setAlignment(HorizontalAlignment.CENTER);
        cs.setVerticalAlignment(VerticalAlignment.CENTER);
        cs.setFillForegroundColor(verde(wb));
        cs.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        cs.setBorderBottom(BorderStyle.MEDIUM);
        cs.setBorderTop(BorderStyle.THIN);
        cs.setBorderLeft(BorderStyle.THIN);
        cs.setBorderRight(BorderStyle.THIN);
        return cs;
    }

    private static XSSFCellStyle estiloNormal(XSSFWorkbook wb, boolean par, boolean anulado) {
        XSSFCellStyle cs = wb.createCellStyle();
        XSSFFont f = wb.createFont();
        f.setFontHeightInPoints((short)10);
        if (anulado) {
            f.setStrikeout(true); f.setColor(rojoTexto(wb));
            cs.setFillForegroundColor(rojoFondo(wb));
            cs.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        } else if (par) {
            cs.setFillForegroundColor(grisAlter(wb));
            cs.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        }
        cs.setFont(f);
        cs.setAlignment(HorizontalAlignment.LEFT);
        cs.setVerticalAlignment(VerticalAlignment.CENTER);
        cs.setBorderBottom(BorderStyle.HAIR);
        return cs;
    }

    private static XSSFCellStyle estiloMoneda(XSSFWorkbook wb, boolean par, boolean anulado) {
        XSSFCellStyle cs = estiloNormal(wb, par, anulado);
        cs.setAlignment(HorizontalAlignment.RIGHT);
        cs.setDataFormat(wb.createDataFormat().getFormat("#,##0.00"));
        return cs;
    }

    private static XSSFCellStyle estiloTotales(XSSFWorkbook wb) {
        XSSFCellStyle cs = wb.createCellStyle();
        XSSFFont f = wb.createFont();
        f.setBold(true); f.setFontHeightInPoints((short)11);
        cs.setFont(f);
        cs.setAlignment(HorizontalAlignment.RIGHT);
        cs.setVerticalAlignment(VerticalAlignment.CENTER);
        cs.setFillForegroundColor(verdeClaro(wb));
        cs.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        cs.setDataFormat(wb.createDataFormat().getFormat("#,##0.00"));
        cs.setBorderTop(BorderStyle.MEDIUM);
        cs.setBorderBottom(BorderStyle.MEDIUM);
        cs.setBorderLeft(BorderStyle.THIN);
        cs.setBorderRight(BorderStyle.THIN);
        return cs;
    }
}