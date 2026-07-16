package util;

import config.EmpresaConfig;
import model.DetalleVenta;
import model.Venta;

import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Genera XML UBL 2.1 con fines académicos.
 * No firma ni envía el documento a SUNAT.
 */
public final class UblXmlGenerator {
    private static final String UBL = "urn:oasis:names:specification:ubl:schema:xsd:Invoice-2";
    private static final String CAC = "urn:oasis:names:specification:ubl:schema:xsd:CommonAggregateComponents-2";
    private static final String CBC = "urn:oasis:names:specification:ubl:schema:xsd:CommonBasicComponents-2";

    private UblXmlGenerator() {
    }

    public static File generarXmlAcademico(Venta venta, File carpeta) throws IOException {
        validar(venta);
        if (carpeta == null) throw new IllegalArgumentException("La carpeta es obligatoria.");
        if (!carpeta.exists() && !carpeta.mkdirs()) throw new IOException("No se pudo crear: " + carpeta);
        String nombre = nombreBase(venta) + ".xml";
        File archivo = new File(carpeta, nombre);

        XMLOutputFactory factory = XMLOutputFactory.newFactory();
        try (OutputStreamWriter out = new OutputStreamWriter(new FileOutputStream(archivo), StandardCharsets.UTF_8)) {
            XMLStreamWriter w = factory.createXMLStreamWriter(out);
            w.writeStartDocument("UTF-8", "1.0");
            w.writeStartElement("Invoice");
            w.writeDefaultNamespace(UBL);
            w.writeNamespace("cac", CAC);
            w.writeNamespace("cbc", CBC);

            elemento(w, CBC, "UBLVersionID", "2.1");
            elemento(w, CBC, "CustomizationID", "2.0");
            elemento(w, CBC, "ProfileID", "0101");
            elemento(w, CBC, "ID", venta.getNumeroDocumento());
            LocalDateTime fecha = fecha(venta);
            elemento(w, CBC, "IssueDate", fecha.format(DateTimeFormatter.ISO_LOCAL_DATE));
            elemento(w, CBC, "IssueTime", fecha.format(DateTimeFormatter.ofPattern("HH:mm:ss")));
            elemento(w, CBC, "InvoiceTypeCode", tipoCodigo(venta));
            elemento(w, CBC, "Note", NumeroALetras.importe(venta.getTotalFinal()));
            elemento(w, CBC, "Note", EmpresaConfig.LEYENDA_ACADEMICA + ". XML NO FIRMADO Y NO ENVIADO A SUNAT.");
            elemento(w, CBC, "DocumentCurrencyCode", EmpresaConfig.MONEDA);

            proveedor(w);
            cliente(w, venta);
            impuestos(w, venta);
            totales(w, venta);

            int linea = 1;
            for (DetalleVenta detalle : venta.getDetalles()) {
                detalle(w, detalle, linea++);
            }

            w.writeEndElement();
            w.writeEndDocument();
            w.flush();
            w.close();
        } catch (XMLStreamException e) {
            throw new IOException("No se pudo generar el XML UBL: " + e.getMessage(), e);
        }
        return archivo;
    }

    public static File generarZipBetaAcademico(Venta venta, File carpeta) throws IOException {
        File xml = generarXmlAcademico(venta, carpeta);
        File zip = new File(carpeta, nombreBase(venta) + ".zip");
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zip))) {
            zos.putNextEntry(new ZipEntry(xml.getName()));
            java.nio.file.Files.copy(xml.toPath(), zos);
            zos.closeEntry();
            zos.putNextEntry(new ZipEntry("LEEME-BETA-ACADEMICO.txt"));
            String texto = "Paquete generado por FarmaPlus con fines académicos.\n"
                    + "No contiene firma digital, CDR ni envío real a SUNAT.\n"
                    + "Modo: BETA ACADÉMICO UBL 2.1.\n";
            zos.write(texto.getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        return zip;
    }

    private static void proveedor(XMLStreamWriter w) throws XMLStreamException {
        w.writeStartElement("cac", "AccountingSupplierParty", CAC);
        w.writeStartElement("cac", "Party", CAC);
        w.writeStartElement("cac", "PartyIdentification", CAC);
        atributoElemento(w, CBC, "ID", EmpresaConfig.RUC, "schemeID", "6");
        w.writeEndElement();
        w.writeStartElement("cac", "PartyName", CAC);
        elemento(w, CBC, "Name", EmpresaConfig.NOMBRE_COMERCIAL);
        w.writeEndElement();
        w.writeStartElement("cac", "PartyLegalEntity", CAC);
        elemento(w, CBC, "RegistrationName", EmpresaConfig.RAZON_SOCIAL);
        w.writeStartElement("cac", "RegistrationAddress", CAC);
        elemento(w, CBC, "ID", "120114");
        elemento(w, CBC, "CityName", EmpresaConfig.PROVINCIA);
        elemento(w, CBC, "CountrySubentity", EmpresaConfig.DEPARTAMENTO);
        elemento(w, CBC, "District", EmpresaConfig.DISTRITO);
        w.writeStartElement("cac", "AddressLine", CAC);
        elemento(w, CBC, "Line", EmpresaConfig.DIRECCION);
        w.writeEndElement();
        w.writeStartElement("cac", "Country", CAC);
        elemento(w, CBC, "IdentificationCode", "PE");
        w.writeEndElement();
        w.writeEndElement();
        w.writeEndElement();
        w.writeEndElement();
        w.writeEndElement();
    }

    private static void cliente(XMLStreamWriter w, Venta venta) throws XMLStreamException {
        String documento = "factura".equalsIgnoreCase(venta.getTipoDocumento())
                ? valor(venta.getRucCliente(), "00000000000")
                : valor(venta.getClienteDocumento(), "00000000");
        String tipoDocumento = "factura".equalsIgnoreCase(venta.getTipoDocumento()) ? "6" : "1";
        String nombre = "factura".equalsIgnoreCase(venta.getTipoDocumento())
                ? valor(venta.getRazonSocial(), "CLIENTE ACADÉMICO")
                : valor(venta.getClienteNombre(), "CONSUMIDOR FINAL");
        w.writeStartElement("cac", "AccountingCustomerParty", CAC);
        w.writeStartElement("cac", "Party", CAC);
        w.writeStartElement("cac", "PartyIdentification", CAC);
        atributoElemento(w, CBC, "ID", documento, "schemeID", tipoDocumento);
        w.writeEndElement();
        w.writeStartElement("cac", "PartyLegalEntity", CAC);
        elemento(w, CBC, "RegistrationName", nombre);
        w.writeEndElement();
        w.writeEndElement();
        w.writeEndElement();
    }

    private static void impuestos(XMLStreamWriter w, Venta venta) throws XMLStreamException {
        w.writeStartElement("cac", "TaxTotal", CAC);
        importe(w, "TaxAmount", venta.getIgv());
        w.writeStartElement("cac", "TaxSubtotal", CAC);
        importe(w, "TaxableAmount", venta.getSubtotal());
        importe(w, "TaxAmount", venta.getIgv());
        w.writeStartElement("cac", "TaxCategory", CAC);
        elemento(w, CBC, "ID", "S");
        elemento(w, CBC, "Percent", "10.00");
        elemento(w, CBC, "TaxExemptionReasonCode", "10");
        w.writeStartElement("cac", "TaxScheme", CAC);
        elemento(w, CBC, "ID", "1000");
        elemento(w, CBC, "Name", "IGV");
        elemento(w, CBC, "TaxTypeCode", "VAT");
        w.writeEndElement();
        w.writeEndElement();
        w.writeEndElement();
        w.writeEndElement();
    }

    private static void totales(XMLStreamWriter w, Venta venta) throws XMLStreamException {
        w.writeStartElement("cac", "LegalMonetaryTotal", CAC);
        importe(w, "LineExtensionAmount", venta.getSubtotal());
        importe(w, "TaxInclusiveAmount", venta.getTotalFinal());
        importe(w, "AllowanceTotalAmount", venta.getDescuento());
        importe(w, "PayableAmount", venta.getTotalFinal());
        w.writeEndElement();
    }

    private static void detalle(XMLStreamWriter w, DetalleVenta d, int linea) throws XMLStreamException {
        BigDecimal divisor = BigDecimal.ONE.add(EmpresaConfig.TASA_IGV);
        BigDecimal valorUnitario = d.getPrecioUnitario().divide(divisor, 6, RoundingMode.HALF_UP);
        BigDecimal valorLinea = d.getSubtotal().divide(divisor, 2, RoundingMode.HALF_UP);
        BigDecimal igvLinea = d.getSubtotal().subtract(valorLinea).setScale(2, RoundingMode.HALF_UP);

        w.writeStartElement("cac", "InvoiceLine", CAC);
        elemento(w, CBC, "ID", String.valueOf(linea));
        atributoElemento(w, CBC, "InvoicedQuantity", String.valueOf(d.getCantidad()), "unitCode", "NIU");
        importe(w, "LineExtensionAmount", valorLinea);
        w.writeStartElement("cac", "PricingReference", CAC);
        w.writeStartElement("cac", "AlternativeConditionPrice", CAC);
        importe(w, "PriceAmount", d.getPrecioUnitario());
        elemento(w, CBC, "PriceTypeCode", "01");
        w.writeEndElement();
        w.writeEndElement();
        w.writeStartElement("cac", "TaxTotal", CAC);
        importe(w, "TaxAmount", igvLinea);
        w.writeStartElement("cac", "TaxSubtotal", CAC);
        importe(w, "TaxableAmount", valorLinea);
        importe(w, "TaxAmount", igvLinea);
        w.writeStartElement("cac", "TaxCategory", CAC);
        elemento(w, CBC, "Percent", "10.00");
        elemento(w, CBC, "TaxExemptionReasonCode", "10");
        w.writeStartElement("cac", "TaxScheme", CAC);
        elemento(w, CBC, "ID", "1000");
        elemento(w, CBC, "Name", "IGV");
        elemento(w, CBC, "TaxTypeCode", "VAT");
        w.writeEndElement();
        w.writeEndElement();
        w.writeEndElement();
        w.writeEndElement();
        w.writeStartElement("cac", "Item", CAC);
        elemento(w, CBC, "Description", valor(d.getMedicamentoNombre(), "Producto"));
        w.writeEndElement();
        w.writeStartElement("cac", "Price", CAC);
        importe(w, "PriceAmount", valorUnitario);
        w.writeEndElement();
        w.writeEndElement();
    }

    private static void elemento(XMLStreamWriter w, String namespace, String nombre, String valor) throws XMLStreamException {
        w.writeStartElement("cbc", nombre, namespace);
        w.writeCharacters(valor == null ? "" : valor);
        w.writeEndElement();
    }

    private static void atributoElemento(XMLStreamWriter w, String namespace, String nombre, String valor,
                                         String atributo, String valorAtributo) throws XMLStreamException {
        w.writeStartElement("cbc", nombre, namespace);
        w.writeAttribute(atributo, valorAtributo);
        w.writeCharacters(valor == null ? "" : valor);
        w.writeEndElement();
    }

    private static void importe(XMLStreamWriter w, String nombre, BigDecimal valor) throws XMLStreamException {
        w.writeStartElement("cbc", nombre, CBC);
        w.writeAttribute("currencyID", EmpresaConfig.MONEDA);
        w.writeCharacters(dinero(valor));
        w.writeEndElement();
    }

    private static String nombreBase(Venta venta) {
        return EmpresaConfig.RUC + "-" + tipoCodigo(venta) + "-" + venta.getNumeroDocumento();
    }

    private static String tipoCodigo(Venta venta) {
        return "factura".equalsIgnoreCase(venta.getTipoDocumento()) ? "01" : "03";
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

    private static void validar(Venta venta) {
        if (venta == null) throw new IllegalArgumentException("La venta es obligatoria.");
        if (venta.getSerie() == null || venta.getCorrelativo() <= 0) {
            throw new IllegalArgumentException("La venta no tiene serie y correlativo.");
        }
        if (venta.getDetalles() == null || venta.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("La venta no contiene productos.");
        }
    }
}
