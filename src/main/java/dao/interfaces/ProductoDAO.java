package dao.interfaces;

import model.Producto;
import java.util.List;

public interface ProductoDAO {
    List<Producto> listarTodos();
    List<Producto> listarConStockTodos();
    List<Producto> listarActivos();
    List<Producto> buscarPorNombre(String nombre);
    Producto buscarPorId(int idMedicamento);
    boolean insertar(Producto producto);
    boolean actualizar(Producto producto);
    boolean eliminar(int idMedicamento);   // cambia estado a 'inactivo'
    /** Usa la vista vw_stock_actual para obtener stock calculado */
    List<Producto> listarConStock();
    /** Productos con stock <= stock_minimo */
    List<Producto> listarStockCritico();
}
