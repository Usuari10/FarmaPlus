package model;

import java.math.BigDecimal;
import javafx.beans.property.*;
import model.Producto;

public class DetalleVenta {
    private int idDetalle;
    private int idPedido;
    private int idMedicamento;
    private String medicamentoNombre; // para mostrar en tabla
    private int cantidad;
    private BigDecimal precioUnitario;

    public DetalleVenta() {}

    public DetalleVenta(int idMedicamento, String medicamentoNombre,
                        int cantidad, BigDecimal precioUnitario) {
        this.idMedicamento = idMedicamento;
        this.medicamentoNombre = medicamentoNombre;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
    }

    /** Calcula cantidad × precio */
    public BigDecimal getSubtotal() {
        if (precioUnitario == null) return BigDecimal.ZERO;
        return precioUnitario.multiply(new BigDecimal(cantidad));
    }

    // Getters & Setters
    public int getIdDetalle() { return idDetalle; }
    public void setIdDetalle(int idDetalle) { this.idDetalle = idDetalle; }

    public int getIdPedido() { return idPedido; }
    public void setIdPedido(int idPedido) { this.idPedido = idPedido; }

    public int getIdMedicamento() { return idMedicamento; }
    public void setIdMedicamento(int idMedicamento) { this.idMedicamento = idMedicamento; }

    public String getMedicamentoNombre() { return medicamentoNombre; }
    public void setMedicamentoNombre(String medicamentoNombre) { this.medicamentoNombre = medicamentoNombre; }

    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }

    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(BigDecimal precioUnitario) { this.precioUnitario = precioUnitario; }

    // Referencia al producto completo (usado por PosController)
    private Producto producto;

    // Constructor usado por PosController: new DetalleVenta(producto, cantidad)
    public DetalleVenta(Producto producto, int cantidad) {
        this.producto = producto;
        this.idMedicamento = producto.getIdMedicamento();
        this.medicamentoNombre = producto.getNombre();
        this.cantidad = cantidad;
        this.precioUnitario = java.math.BigDecimal.valueOf(producto.getPrecio());
    }

    public Producto getProducto() { return producto; }

    public IntegerProperty cantidadProperty() {
        return new SimpleIntegerProperty(cantidad);
    }
    public DoubleProperty subtotalProperty() {
        return new SimpleDoubleProperty(getSubtotal().doubleValue());
    }
}