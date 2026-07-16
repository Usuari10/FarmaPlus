package config;

import java.math.BigDecimal;

/**
 * Datos académicos usados en reportes y comprobantes de Farma Plus.
 */
public final class EmpresaConfig {
    public static final String NOMBRE_COMERCIAL = "Farma Plus";
    public static final String RAZON_SOCIAL = "Farma Plus S.A.C.";
    public static final String RUC = "13579246810";
    public static final String ACTIVIDAD = "Venta de medicamentos al público";
    public static final String DIRECCION = "Av. Intiwatana";
    public static final String DEPARTAMENTO = "Junín";
    public static final String PROVINCIA = "Huancayo";
    public static final String DISTRITO = "El Tambo";
    public static final String TELEFONO = "903326806";
    public static final String CORREO = "71102530e@gmail.com";
    public static final String MONEDA = "PEN";
    public static final String SERIE_BOLETA = "B001";
    public static final String SERIE_FACTURA = "F001";
    public static final BigDecimal TASA_IGV = new BigDecimal("0.10");
    public static final String LOGO_RECURSO = "/images/logo-farmaplus.png";
    public static final String ISOTIPO_RECURSO = "/images/isotipo-farmaplus.png";
    public static final String LEYENDA_ACADEMICA = "DOCUMENTO ACADÉMICO - NO VÁLIDO COMO COMPROBANTE TRIBUTARIO";

    private EmpresaConfig() {
    }

    public static String direccionCompleta() {
        return DIRECCION + " - " + DISTRITO + ", " + PROVINCIA + ", " + DEPARTAMENTO;
    }
}
