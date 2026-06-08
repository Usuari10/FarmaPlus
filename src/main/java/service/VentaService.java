package service;

import dao.impl.VentaDAOImpl;
import dao.interfaces.VentaDAO;
import model.Venta;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;


public class VentaService {

    private final VentaDAO dao = new VentaDAOImpl();

    /**
     * Registra la venta completa.
     * Valida que haya al menos un ítem y un método de pago.
     *
     * @return id_pedido generado, o -1 con mensaje de error
     * @throws IllegalArgumentException si falla validación básica
     * @throws RuntimeException si el trigger detecta stock insuficiente
     */
    public int procesarVenta(Venta venta) {
        // Validaciones
        if (venta.getDetalles() == null || venta.getDetalles().isEmpty())
            throw new IllegalArgumentException("La venta debe tener al menos un producto.");
        if (venta.getMetodoPago() == null || venta.getMetodoPago().isBlank())
            throw new IllegalArgumentException("Debe seleccionar un método de pago.");
        if (venta.getTipoDocumento() == null)
            venta.setTipoDocumento("boleta");
        if (venta.getDescuento() == null)
            venta.setDescuento(BigDecimal.ZERO);

        // Establecer fecha actual si no se ha establecido
        if (venta.getFechaPedido() == null) {
            venta.setFechaPedido(LocalDateTime.now());
            venta.setFechaEmision(LocalDateTime.now());
        }

        // Calcular totales
        venta.calcularTotales();

        // Establecer estado inicial
        if (venta.getEstadoPago() == null) {
            venta.setEstadoPago("pagado");
        }
        if (venta.getEstadoPedido() == null) {
            venta.setEstadoPedido("procesado");
        }

        // Guardar en BD
        int resultado = dao.registrarVentaCompleta(venta);
        if (resultado == -1)
            throw new RuntimeException("No se pudo registrar la venta. Verifica el stock disponible.");

        // Actualizar ID de pedido generado
        venta.setIdPedido(resultado);

        return resultado;
    }

    public List<Venta> obtenerPorFecha(LocalDate desde, LocalDate hasta) {
        return dao.listarPorFecha(desde, hasta);
    }

    public List<Venta> obtenerHoy() {
        LocalDate hoy = LocalDate.now();
        return dao.listarPorFecha(hoy, hoy);
    }

    public List<Venta> obtenerPorCliente(int idCliente) {
        return dao.listarPorCliente(idCliente);
    }

    public Venta obtenerPorId(int idPedido) {
        return dao.buscarPorId(idPedido);
    }

    public boolean anular(int idPedido) {
        Venta venta = obtenerPorId(idPedido);
        if (venta != null) {
            venta.setEstadoPago("anulado");
            return dao.anularVenta(idPedido);
        }
        return false;
    }

    /** Calcula el total de ventas de una lista (para reportes) */
    public BigDecimal calcularTotal(List<Venta> ventas) {
        return ventas.stream()
                .filter(v -> !"anulado".equals(v.getEstadoPago()))
                .map(Venta::getTotalFinal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Map<String, Double> ventasPorDia(int dias) {
        return dao.ventasPorDia(dias);
    }
    public Map<String, Integer> topProductosVendidos(int limite) {
        return dao.topProductosVendidos(limite);
    }
}
