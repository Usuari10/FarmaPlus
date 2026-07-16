package util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Convierte importes positivos a texto en español para comprobantes académicos. */
public final class NumeroALetras {
    private static final String[] UNIDADES = {
            "", "UNO", "DOS", "TRES", "CUATRO", "CINCO", "SEIS", "SIETE", "OCHO", "NUEVE",
            "DIEZ", "ONCE", "DOCE", "TRECE", "CATORCE", "QUINCE", "DIECISÉIS", "DIECISIETE",
            "DIECIOCHO", "DIECINUEVE", "VEINTE", "VEINTIUNO", "VEINTIDÓS", "VEINTITRÉS",
            "VEINTICUATRO", "VEINTICINCO", "VEINTISÉIS", "VEINTISIETE", "VEINTIOCHO", "VEINTINUEVE"
    };

    private NumeroALetras() {
    }

    public static String importe(BigDecimal valor) {
        if (valor == null) valor = BigDecimal.ZERO;
        BigDecimal normalizado = valor.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        long entero = normalizado.longValue();
        int centimos = normalizado.remainder(BigDecimal.ONE).movePointRight(2).intValue();
        return convertir(entero) + " CON " + String.format("%02d/100 SOLES", centimos);
    }

    private static String convertir(long n) {
        if (n == 0) return "CERO";
        if (n < 30) return UNIDADES[(int) n];
        if (n < 100) {
            int decena = (int) (n / 10);
            int unidad = (int) (n % 10);
            String[] decenas = {"", "", "", "TREINTA", "CUARENTA", "CINCUENTA", "SESENTA", "SETENTA", "OCHENTA", "NOVENTA"};
            return decenas[decena] + (unidad == 0 ? "" : " Y " + UNIDADES[unidad]);
        }
        if (n == 100) return "CIEN";
        if (n < 1000) {
            int centena = (int) (n / 100);
            long resto = n % 100;
            String[] centenas = {"", "CIENTO", "DOSCIENTOS", "TRESCIENTOS", "CUATROCIENTOS", "QUINIENTOS", "SEISCIENTOS", "SETECIENTOS", "OCHOCIENTOS", "NOVECIENTOS"};
            return centenas[centena] + (resto == 0 ? "" : " " + convertir(resto));
        }
        if (n < 1_000_000) {
            long miles = n / 1000;
            long resto = n % 1000;
            String prefijo = miles == 1 ? "MIL" : convertir(miles) + " MIL";
            return prefijo + (resto == 0 ? "" : " " + convertir(resto));
        }
        if (n < 1_000_000_000) {
            long millones = n / 1_000_000;
            long resto = n % 1_000_000;
            String prefijo = millones == 1 ? "UN MILLÓN" : convertir(millones) + " MILLONES";
            return prefijo + (resto == 0 ? "" : " " + convertir(resto));
        }
        return String.valueOf(n);
    }
}
