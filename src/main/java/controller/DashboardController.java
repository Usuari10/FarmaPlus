package controller;

import dao.impl.ClienteDAOImpl;
import dao.impl.ProductoDAOImpl;
import javafx.animation.FadeTransition;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.util.Duration;
import model.Venta;
import service.VentaService;
import service.GestionService;
import util.DataStore;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public class DashboardController {

    @FXML private GridPane kpiGrid;
    @FXML private LineChart<String, Number> salesChart;
    @FXML private BarChart<String, Number> productsChart;

    @FXML private Label lblVentasHoy;
    @FXML private Label lblTotalProductos;
    @FXML private Label lblStockBajo;
    @FXML private Label lblClientesTotales;
    @FXML private Label lblGananciaHoy, lblLotesVencer, lblRecetasPendientes, lblEstadoCaja;
    @FXML private Label lblStockValorizado, lblComprasPendientes;
    private final GestionService gestionService = new GestionService();

    @FXML
    public void initialize() {
        setupSalesChart();
        setupProductsChart();
        animateEntrance();
        cargarKPIs();
    }

    private void cargarKPIs() {
        try {
            // Ventas de hoy
            VentaService vs = DataStore.getInstance().getVentaService();
            List<Venta> ventasHoy = vs.obtenerPorFecha(LocalDate.now(), LocalDate.now());
            BigDecimal totalHoy = BigDecimal.ZERO;
            for (Venta v : ventasHoy) {
                if ("pagado".equals(v.getEstadoPago()) && v.getTotalFinal() != null)
                    totalHoy = totalHoy.add(v.getTotalFinal());
            }
            if (lblVentasHoy != null)
                lblVentasHoy.setText(String.format("S/ %.2f", totalHoy));

            // Total productos activos
            int totalProductos = new ProductoDAOImpl().listarActivos().size();
            if (lblTotalProductos != null)
                lblTotalProductos.setText(String.valueOf(totalProductos));

            // Stock bajo / crítico
            int stockBajo = new ProductoDAOImpl().listarStockCritico().size();
            if (lblStockBajo != null)
                lblStockBajo.setText(String.valueOf(stockBajo));

            // Clientes totales
            int clientes = new ClienteDAOImpl().listarTodos().size();
            if (lblClientesTotales != null)
                lblClientesTotales.setText(String.valueOf(clientes));

            Map<String, BigDecimal> resumen = gestionService.resumenDashboard();
            if (lblGananciaHoy != null) lblGananciaHoy.setText("S/ " + resumen.getOrDefault("gananciaHoy", BigDecimal.ZERO).setScale(2, java.math.RoundingMode.HALF_UP));
            if (lblLotesVencer != null) lblLotesVencer.setText(String.valueOf(resumen.getOrDefault("lotesPorVencer", BigDecimal.ZERO).intValue()));
            if (lblRecetasPendientes != null) lblRecetasPendientes.setText(String.valueOf(gestionService.contarRecetasPendientes()));
            if (lblEstadoCaja != null) lblEstadoCaja.setText(gestionService.obtenerCajaAbierta() == null ? "CERRADA" : "ABIERTA");
            if (lblStockValorizado != null) lblStockValorizado.setText("S/ " + resumen.getOrDefault("stockValorizado", BigDecimal.ZERO).setScale(2, java.math.RoundingMode.HALF_UP));
            if (lblComprasPendientes != null) lblComprasPendientes.setText(String.valueOf(resumen.getOrDefault("comprasPendientes", BigDecimal.ZERO).intValue()));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void setupSalesChart() {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Ventas Actuales");
        VentaService vs;
        vs = DataStore.getInstance().getVentaService();
        Map<String, Double> datos = vs.ventasPorDia(7);
        if (datos.isEmpty()) {
            for (String dia : new String[]{"Lun","Mar","Mié","Jue","Vie","Sáb","Dom"})
                series.getData().add(new XYChart.Data<>(dia, 0));
        } else {
            datos.forEach((fecha, total) ->
                    series.getData().add(new XYChart.Data<>(fecha, total)));
        }
        salesChart.getData().setAll(series);
    }

    private void setupProductsChart() {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        VentaService vs = DataStore.getInstance().getVentaService();
        Map<String, Integer> datos = vs.topProductosVendidos(5);
        if (datos.isEmpty()) {
            series.getData().add(new XYChart.Data<>("Sin datos", 0));
        } else {
            datos.forEach((nombre, cant) ->
                    series.getData().add(new XYChart.Data<>(nombre, cant)));
        }
        productsChart.getData().setAll(series);
    }



    private void animateEntrance() {
        int delay = 0;
        for (Node card : kpiGrid.getChildren()) {
            card.setOpacity(0);
            FadeTransition ft = new FadeTransition(Duration.millis(600), card);
            ft.setFromValue(0.0);
            ft.setToValue(1.0);
            ft.setDelay(Duration.millis(delay));
            ft.play();
            delay += 150;
        }
    }
}