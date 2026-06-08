package controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import model.Producto;
import util.DataStore;
import dao.impl.ProductoDAOImpl;
import java.math.BigDecimal;
import java.util.List;

public class ProductosController {

    @FXML private TableView<Producto> tablaProductos;
    @FXML private TableColumn<Producto, String> colCodigo, colNombre, colCategoria;
    @FXML private TableColumn<Producto, Double> colPrecio;
    @FXML private TableColumn<Producto, Integer> colStock;

    @FXML private TextField txtCodigo, txtNombre, txtPrecio, txtStock, txtBuscar;
    @FXML private ComboBox<String> cmbCategoria;

    @FXML private TextField txtPrecioCompra;
    private ObservableList<Producto> inventario;
    private final ProductoDAOImpl dao = new ProductoDAOImpl();
    private Producto productoSeleccionado;

    @FXML
    public void initialize() {
        cargarInventario();

        List<String> categorias = dao.obtenerCategorias();
        cmbCategoria.setItems(FXCollections.observableArrayList(categorias));
        cmbCategoria.setEditable(true);

        configurarTabla();

        // Listener para selección de tabla - SIN lambda problemática
        tablaProductos.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                productoSeleccionado = newSelection;
                cargarDatosFormulario(newSelection);
            }
        });

        // Listener para búsqueda - SIN lambda problemática
        txtBuscar.textProperty().addListener((obs, oldVal, newVal) -> {
            buscarProducto(newVal);
        });
    }

    private void cargarInventario() {
        List<Producto> lista = dao.listarConStock();
        System.out.println("Productos cargados: " + lista.size());
        inventario = FXCollections.observableArrayList(lista);
        DataStore.getInstance().getInventario().setAll(inventario);
        tablaProductos.setItems(inventario);
        tablaProductos.refresh();
    }
    private void configurarTabla() {
        colCodigo.setCellValueFactory(cellData -> {
            String codigo = cellData.getValue().getCodigo();
            if (codigo == null || codigo.isEmpty()) {
                return new javafx.beans.property.SimpleStringProperty("SIN SKU");
            }
            return cellData.getValue().codigoProperty();
        });
        colNombre.setCellValueFactory(cellData -> cellData.getValue().nombreProperty());
        colCategoria.setCellValueFactory(cellData -> {
            String categoria = cellData.getValue().getCategoria();
            if (categoria == null || categoria.isEmpty()) {
                categoria = cellData.getValue().getCategoriaNombre();
            }
            return new javafx.beans.property.SimpleStringProperty(categoria != null ? categoria : "Sin categoría");
        });
        colPrecio.setCellValueFactory(cellData -> cellData.getValue().precioProperty().asObject());
        colStock.setCellValueFactory(cellData -> cellData.getValue().stockProperty().asObject());
        tablaProductos.setItems(inventario);
    }

    private void cargarDatosFormulario(Producto p) {
        if (p == null) return;

        txtCodigo.setText(p.getCodigo() != null ? p.getCodigo() : "");
        txtNombre.setText(p.getNombre() != null ? p.getNombre() : "");
        txtPrecio.setText(String.valueOf(p.getPrecio()));
        txtStock.setText(String.valueOf(p.getStock()));

        String categoria = p.getCategoria();
        if (categoria == null || categoria.isEmpty()) {
            categoria = p.getCategoriaNombre();
        }
        cmbCategoria.setValue(categoria);

        // Habilitar/Deshabilitar campos según sea nuevo o existente
        txtCodigo.setDisable(p.getIdMedicamento() > 0);
    }



    @FXML
    private void guardarProducto() {
        try {
            String codigo = txtCodigo.getText();
            if (codigo == null) codigo = "";
            codigo = codigo.trim().toUpperCase();

            String nombre = txtNombre.getText();
            if (nombre == null) nombre = "";
            nombre = nombre.trim();

            String categoria = cmbCategoria.getValue();
            if (categoria == null) categoria = "";
            categoria = categoria.trim();

            if (codigo.isEmpty()) {
                mostrarAlerta("Campo requerido", "El código SKU es obligatorio.\nEjemplo: MED001, PARACET001");
                txtCodigo.requestFocus();
                return;
            }

            if (nombre.isEmpty()) {
                mostrarAlerta("Campo requerido", "El nombre del producto es obligatorio.");
                txtNombre.requestFocus();
                return;
            }

            if (categoria.isEmpty()) {
                mostrarAlerta("Campo requerido", "Debe seleccionar o escribir una categoría.");
                cmbCategoria.requestFocus();
                return;
            }

            double precio;
            try {
                String precioText = txtPrecio.getText();
                if (precioText == null || precioText.trim().isEmpty()) {
                    mostrarAlerta("Campo requerido", "Debe ingresar un precio.");
                    txtPrecio.requestFocus();
                    return;
                }
                precio = Double.parseDouble(precioText.trim());
                if (precio < 0) {
                    mostrarAlerta("Error de formato", "El precio debe ser mayor o igual a 0.");
                    txtPrecio.requestFocus();
                    return;
                }
            } catch (NumberFormatException e) {
                mostrarAlerta("Error de formato", "El precio debe ser un número válido (ej: 15.50)");
                txtPrecio.requestFocus();
                return;
            }

            double precioCompra;
            try {
                String pcText = txtPrecioCompra.getText();
                if (pcText == null || pcText.trim().isEmpty()) {
                    mostrarAlerta("Campo requerido", "Debe ingresar el precio de compra.");
                    txtPrecioCompra.requestFocus();
                    return;
                }
                precioCompra = Double.parseDouble(pcText.trim());
                if (precioCompra < 0) {
                    mostrarAlerta("Error de formato", "El precio de compra debe ser mayor o igual a 0.");
                    txtPrecioCompra.requestFocus();
                    return;
                }
            } catch (NumberFormatException e) {
                mostrarAlerta("Error de formato", "El precio de compra debe ser un número válido (ej: 10.50)");
                txtPrecioCompra.requestFocus();
                return;
            }

            int stock;
            try {
                String stockText = txtStock.getText();
                if (stockText == null || stockText.trim().isEmpty()) {
                    mostrarAlerta("Campo requerido", "Debe ingresar el stock.");
                    txtStock.requestFocus();
                    return;
                }
                stock = Integer.parseInt(stockText.trim());
                if (stock < 0) {
                    mostrarAlerta("Error de formato", "El stock debe ser mayor o igual a 0.");
                    txtStock.requestFocus();
                    return;
                }
            } catch (NumberFormatException e) {
                mostrarAlerta("Error de formato", "El stock debe ser un número entero válido.");
                txtStock.requestFocus();
                return;
            }

            int idCategoria = dao.obtenerIdCategoria(categoria);
            if (idCategoria == -1) {
                mostrarAlerta("Error", "La categoría seleccionada no existe en la base de datos.");
                return;
            }

            boolean esEdicion = (productoSeleccionado != null && productoSeleccionado.getIdMedicamento() > 0);

            if (esEdicion) {
                // Actualizar producto existente
                // ✅ Primero guardar el stock anterior ANTES de modificar nada
                int stockAnterior = productoSeleccionado.getStock();

                // Luego setear los demás campos
                productoSeleccionado.setNombre(nombre);
                productoSeleccionado.setCategoria(categoria);
                productoSeleccionado.setIdCategoria(idCategoria);
                productoSeleccionado.setPrecioCompra(BigDecimal.valueOf(precioCompra));
                productoSeleccionado.setPrecio(precio);
                productoSeleccionado.setPrecioVenta(BigDecimal.valueOf(precio));
                productoSeleccionado.setStock(stock);

                boolean ok = dao.actualizar(productoSeleccionado);

                if (ok && stockAnterior != stock) {
                    int diferencia = stock - stockAnterior;
                    dao.ajustarStock(productoSeleccionado.getIdMedicamento(), diferencia, 1); // 1 = id usuario por defecto
                }
                if (ok) {
                    cargarInventario();
                    tablaProductos.refresh();
                    mostrarInfo("Producto actualizado correctamente.");
                    limpiarFormulario();
                } else {
                    mostrarAlerta("Error", "No se pudo actualizar el producto.");
                }
            } else {
                // Crear nuevo producto
                boolean codigoExiste = false;

                codigoExiste = dao.existeCodigo(codigo);

                if (codigoExiste) {
                    mostrarAlerta("Código duplicado",
                            "Ya existe un producto con el código '" + codigo + "'.\nUse un código diferente.");
                    txtCodigo.requestFocus();
                    return;
                }

                Producto nuevo = new Producto(codigo, nombre, categoria, precio, stock);
                nuevo.setIdCategoria(idCategoria);
                nuevo.setPrecioCompra(BigDecimal.valueOf(precioCompra));
                nuevo.setPrecioVenta(BigDecimal.valueOf(precio));

                boolean ok = dao.insertar(nuevo);
                System.out.println("Insertar ok: " + ok);
                System.out.println("ID generado: " + nuevo.getIdMedicamento());
                System.out.println("Stock a insertar: " + stock);

                if (ok) {
                    if (stock > 0) {
                        boolean movOk = dao.ajustarStock(nuevo.getIdMedicamento(), stock, 1);
                        System.out.println("Movimiento ok: " + movOk);
                    }
                    cargarInventario();
                    mostrarInfo("Producto guardado correctamente.\nCódigo: " + codigo);
                    limpiarFormulario();
                } else {
                    mostrarAlerta("Error", "No se pudo guardar el producto.");
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            mostrarAlerta("Error inesperado", "Ocurrió un error al guardar:\n" + e.getMessage());
        }
    }

    @FXML
    private void eliminarProducto() {
        if (productoSeleccionado == null) {
            mostrarAlerta("Selección", "Seleccione un producto de la tabla para eliminar.");
            return;
        }

        // Guardar referencias en variables finales para usar en la lambda
        final Producto productoAEliminar = productoSeleccionado;
        final String nombreProducto = productoAEliminar.getNombre();
        final String codigoProducto = productoAEliminar.getCodigo() != null ? productoAEliminar.getCodigo() : "N/A";

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmar eliminación");
        confirm.setHeaderText(null);
        confirm.setContentText("¿Está seguro de eliminar el producto?\n\n" +
                "Producto: " + nombreProducto + "\n" +
                "Código: " + codigoProducto);

        ButtonType btnYes = ButtonType.YES;
        ButtonType btnNo = ButtonType.NO;
        confirm.getButtonTypes().setAll(btnYes, btnNo);

        // Manejar la respuesta sin lambda problemática
        confirm.showAndWait().ifPresent(response -> {
            if (response == btnYes) {
                try {
                    boolean ok = dao.eliminar(productoAEliminar.getIdMedicamento());
                    System.out.println("Eliminar ok: " + ok);
                    if (ok) {
                        System.out.println("Antes de cargarInventario");
                        cargarInventario();
                        System.out.println("Antes de limpiarFormulario");
                        limpiarFormulario();
                        System.out.println("Antes de mostrarInfo");
                        mostrarInfo("Producto eliminado correctamente.");
                        System.out.println("Todo ok");
                    }else {
                        mostrarAlerta("Error", "No se pudo eliminar el producto.");
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    mostrarAlerta("Error", "Error al eliminar: " + e.getMessage());
                }
            }
        });
    }

    @FXML
    private void limpiarFormulario() {
        txtCodigo.setText("");
        txtCodigo.setDisable(false);
        txtNombre.setText("");
        txtPrecio.setText("");
        txtStock.setText("");
        cmbCategoria.setValue(null);
        productoSeleccionado = null;
        tablaProductos.getSelectionModel().clearSelection();
        txtCodigo.requestFocus();
        txtPrecioCompra.clear();
    }

    private void buscarProducto(String texto) {
        if (texto == null || texto.isEmpty()) {
            tablaProductos.setItems(inventario);
            return;
        }

        String lower = texto.toLowerCase();
        ObservableList<Producto> filtrados = FXCollections.observableArrayList();

        for (Producto p : inventario) {
            String nombre = p.getNombre() != null ? p.getNombre().toLowerCase() : "";
            String codigo = p.getCodigo() != null ? p.getCodigo().toLowerCase() : "";

            if (nombre.contains(lower) || codigo.contains(lower)) {
                filtrados.add(p);
            }
        }
        tablaProductos.setItems(filtrados);
    }

    private void mostrarAlerta(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.WARNING, mensaje);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    private void mostrarInfo(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, mensaje);
        alert.setTitle("Éxito");
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}