package model;

import java.math.BigDecimal;
import java.time.LocalDate;
import javafx.beans.property.*;

public class Producto {
    private int idMedicamento;
    private String codigo;  // ← NUEVO: campo para SKU
    private String nombre;
    private String laboratorio;
    private String presentacion;
    private String formaFarmaceutica;
    private String concentracion;
    private int idCategoria;
    private String categoriaNombre;
    private BigDecimal precioCompra;
    private BigDecimal precioVenta;
    private int stockMinimo;
    private LocalDate fechaVencimiento;
    private boolean requiereReceta;
    private String codigoBarras;
    private String ubicacion;
    private String estado;
    private int stock;

    // Propiedades JavaFX para TableView
    private final StringProperty codigoProperty = new SimpleStringProperty();
    private final StringProperty nombreProperty = new SimpleStringProperty();
    private final StringProperty categoriaProperty = new SimpleStringProperty();
    private final DoubleProperty precioProperty = new SimpleDoubleProperty();
    private final IntegerProperty stockProperty = new SimpleIntegerProperty();

    // Constructores
    public Producto() {}

    // Constructor para UI (ProductosController)
    public Producto(String codigo, String nombre, String categoria, double precio, int stock) {
        setCodigo(codigo);
        this.nombre = nombre;
        setCategoria(categoria);
        setPrecio(precio);
        this.stock = stock;
        this.precioVenta = BigDecimal.valueOf(precio);
        this.precioCompra = BigDecimal.valueOf(precio * 0.6); // 60% del precio venta
        this.categoriaNombre = categoria;
        this.stockProperty.set(stock);
    }

    // Getters y Setters
    public int getIdMedicamento() { return idMedicamento; }
    public void setIdMedicamento(int idMedicamento) {
        this.idMedicamento = idMedicamento;
    }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) {
        this.codigo = codigo;
        codigoProperty.set(codigo);
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) {
        this.nombre = nombre;
        nombreProperty.set(nombre);
    }

    public String getLaboratorio() { return laboratorio; }
    public void setLaboratorio(String laboratorio) { this.laboratorio = laboratorio; }

    public String getPresentacion() { return presentacion; }
    public void setPresentacion(String presentacion) { this.presentacion = presentacion; }

    public String getFormaFarmaceutica() { return formaFarmaceutica; }
    public void setFormaFarmaceutica(String formaFarmaceutica) { this.formaFarmaceutica = formaFarmaceutica; }

    public String getConcentracion() { return concentracion; }
    public void setConcentracion(String concentracion) { this.concentracion = concentracion; }

    public int getIdCategoria() { return idCategoria; }
    public void setIdCategoria(int idCategoria) { this.idCategoria = idCategoria; }

    public String getCategoriaNombre() { return categoriaNombre; }
    public void setCategoriaNombre(String categoriaNombre) {
        this.categoriaNombre = categoriaNombre;
        categoriaProperty.set(categoriaNombre);
    }

    public BigDecimal getPrecioCompra() { return precioCompra; }
    public void setPrecioCompra(BigDecimal precioCompra) { this.precioCompra = precioCompra; }

    public BigDecimal getPrecioVenta() { return precioVenta; }
    public void setPrecioVenta(BigDecimal precioVenta) {
        this.precioVenta = precioVenta;
        setPrecio(precioVenta.doubleValue());
    }

    public int getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(int stockMinimo) { this.stockMinimo = stockMinimo; }

    public LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public void setFechaVencimiento(LocalDate fechaVencimiento) { this.fechaVencimiento = fechaVencimiento; }

    public boolean isRequiereReceta() { return requiereReceta; }
    public boolean getRequiereReceta() { return requiereReceta; }
    public void setRequiereReceta(boolean requiereReceta) { this.requiereReceta = requiereReceta; }
    public String getCodigoBarras() { return codigoBarras; }
    public void setCodigoBarras(String codigoBarras) { this.codigoBarras = codigoBarras; }
    public String getUbicacion() { return ubicacion; }
    public void setUbicacion(String ubicacion) { this.ubicacion = ubicacion; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public int getStock() { return stock; }
    public void setStock(int stock) {
        this.stock = stock;
        stockProperty.set(stock);
    }

    // Alias para compatibilidad
    public int getStockActual() { return stock; }
    public void setStockActual(int stock) { setStock(stock); }

    // Propiedades JavaFX
    public StringProperty codigoProperty() { return codigoProperty; }
    public StringProperty nombreProperty() { return nombreProperty; }
    public StringProperty categoriaProperty() { return categoriaProperty; }
    public DoubleProperty precioProperty() { return precioProperty; }
    public IntegerProperty stockProperty() { return stockProperty; }

    public String getCategoria() { return categoriaProperty.get(); }
    public void setCategoria(String v) { categoriaProperty.set(v); }

    public double getPrecio() { return precioProperty.get(); }
    public void setPrecio(double v) { precioProperty.set(v); }

    @Override
    public String toString() { return nombre + " (" + codigo + ")"; }
}