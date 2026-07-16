package service;

import dao.impl.ProductoDAOImpl;
import dao.interfaces.ProductoDAO;
import model.Producto;
import util.Permisos;

import java.util.List;

/**
 * Lógica de negocio para medicamentos/productos.
 * Los Controllers llaman a esta clase, nunca al DAO directamente.
 */
public class ProductoService {

    private final ProductoDAO dao = new ProductoDAOImpl();

    public List<Producto> obtenerTodos() {
        return dao.listarTodos();
    }

    public List<Producto> obtenerActivos() {
        return dao.listarActivos();
    }

    /** Lista con stock calculado desde la vista vw_stock_actual */
    public List<Producto> obtenerConStock() {
        return dao.listarConStock();
    }

    public List<Producto> obtenerStockCritico() {
        return dao.listarStockCritico();
    }

    public List<Producto> buscar(String texto) {
        return dao.buscarPorNombre(texto);
    }

    public Producto obtenerPorId(int id) {
        return dao.buscarPorId(id);
    }

    /**
     * Guarda o actualiza según si el producto tiene id > 0.
     * @return true si se guardó correctamente
     */
    public boolean guardar(Producto p) {
        Permisos.exigir(Permisos.puedeGestionarProductos(), "No tiene permisos para modificar productos.");
        // Validaciones básicas
        if (p.getNombre() == null || p.getNombre().isBlank()) return false;
        if (p.getPrecioVenta() == null) return false;

        if (p.getIdMedicamento() == 0) {
            return dao.insertar(p);
        } else {
            return dao.actualizar(p);
        }
    }

    public boolean eliminar(int id) {
        Permisos.exigir(Permisos.esAdmin(), "Solo el administrador puede eliminar productos.");
        return dao.eliminar(id);
    }
}