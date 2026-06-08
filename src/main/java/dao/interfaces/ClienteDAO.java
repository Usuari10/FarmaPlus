package dao.interfaces;

import model.Cliente;
import java.util.List;

public interface ClienteDAO {
    List<Cliente> listarTodos();
    Cliente buscarPorId(int idCliente);
    Cliente buscarPorDni(String dni);
    boolean insertar(Cliente cliente);
    boolean actualizar(Cliente cliente);
    boolean eliminar(int idCliente); // estado = 'inactivo'
}
