package util;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class MejorasEstructuraTest {

    @Test
    void migracionIncluyeLosModulosPrincipales() throws Exception {
        var recurso = MejorasEstructuraTest.class.getResourceAsStream(
                "/database/actualizacion_farmaplus_12_mejoras.sql"
        );
        assertNotNull(recurso, "La migración debe estar incluida en resources/database");
        String sql = new String(recurso.readAllBytes(), StandardCharsets.UTF_8).toLowerCase();

        for (String tabla : new String[]{
                "lote_medicamento", "detalle_venta_lote", "compra", "receta",
                "auditoria", "caja", "devolucion", "inventario_fisico", "backup_historial"
        }) {
            assertTrue(sql.contains("create table if not exists " + tabla),
                    "Falta la tabla de mejora: " + tabla);
        }
        assertTrue(sql.contains("vw_reporte_rentabilidad"));
        assertTrue(sql.contains("comprobante_correlativo"));
    }
}
