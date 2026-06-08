package util;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import model.Cliente;
import model.Producto;
import dao.impl.ClienteDAOImpl;
import dao.impl.UsuarioDAOImpl;
import model.Usuario;
import service.VentaService;

public class DataStore {
    private final ObservableList<Producto> inventario;
    private final ObservableList<Cliente> clientes; // ¡Nueva lista!

    private DataStore() {
        inventario = FXCollections.observableArrayList(
                new dao.impl.ProductoDAOImpl().listarConStock()
        );

        clientes = FXCollections.observableArrayList(
                new ClienteDAOImpl().listarTodos()
        );
        }

    // Reemplaza el campo estático:
    // private static DataStore instance;
    // por este holder interno:

    private static class Holder {
        private static final DataStore INSTANCE = new DataStore();
    }

    public static DataStore getInstance() {
        return Holder.INSTANCE;
    }

    public ObservableList<Producto> getInventario() { return inventario; }
    public ObservableList<Cliente> getClientes() { return clientes; } // Nuevo getter
    private final VentaService ventaService = new VentaService();
    private Usuario usuarioActual;

    public void recargarClientes() {
        clientes.setAll(new ClienteDAOImpl().listarTodos());
    }
    public VentaService getVentaService() { return ventaService; }

    public Usuario getUsuarioActual() { return usuarioActual; }
    public void setUsuarioActual(Usuario u) { this.usuarioActual = u; }
    public int getIdUsuarioActual() {
        return usuarioActual != null ? usuarioActual.getIdUsuario() : 1;
    }

}