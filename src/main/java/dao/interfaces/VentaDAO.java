package dao.interfaces;

import model.Venta;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;


public interface VentaDAO {
    /**
     * Registra la venta completa en una sola transacción:
     *  1. INSERT INTO pedido
     *  2. INSERT INTO detalles_pedido (el trigger maneja el stock)
     *  3. INSERT INTO boleta_factura
     * Devuelve el id_pedido generado o -1 si falló.
     */
    int registrarVentaCompleta(Venta venta);

    List<Venta> listarPorFecha(LocalDate desde, LocalDate hasta);
    List<Venta> listarPorCliente(int idCliente);
    Venta buscarPorId(int idPedido);
    boolean anularVenta(int idPedido);
    boolean anularVenta(int idPedido, int idUsuario, String motivo);

    /** Siguiente correlativo para una serie dada (B001 o F001) */
    int obtenerSiguienteCorrelativo(String serie);

    /** Ventas por día de los últimos N días (para gráfico de líneas) */
    Map<String, Double> ventasPorDia(int dias);

    /**
     * Top N productos más vendidos (para gráfico de barras)
     */
    Map<String, Integer> topProductosVendidos(int limite);
}
