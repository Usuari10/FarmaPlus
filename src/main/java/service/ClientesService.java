package service;

import dao.impl.ClienteDAOImpl;
import dao.interfaces.ClienteDAO;
import model.Cliente;

import java.util.List;

public class ClientesService {

    private final ClienteDAO dao = new ClienteDAOImpl();

    public List<Cliente> obtenerTodos() {
        return dao.listarTodos();
    }

    public Cliente buscarPorDni(String dni) {
        return dao.buscarPorDni(dni);
    }

    public Cliente obtenerPorId(int id) {
        return dao.buscarPorId(id);
    }

    public boolean guardar(Cliente c) {
        if (c.getNombre() == null || c.getNombre().isBlank()) return false;
        if (c.getDni() == null || c.getDni().isBlank()) return false;

        if (c.getIdCliente() == 0) {
            return dao.insertar(c);
        } else {
            return dao.actualizar(c);
        }
    }

    public boolean eliminar(int id) {
        return dao.eliminar(id);
    }

    /**
     * Busca o crea un cliente con solo el DNI.
     * Útil en el POS cuando el cliente escribe su DNI rápidamente.
     */
    public Cliente buscarOCrearPorDni(String dni, String nombre, String apellido) {
        Cliente c = dao.buscarPorDni(dni);
        if (c != null) return c;
        // Crear cliente mínimo
        c = new Cliente();
        c.setTipoDocumento("DNI");
        c.setDni(dni);
        c.setNombre(nombre != null ? nombre : "Sin nombre");
        c.setApellido(apellido != null ? apellido : "");
        dao.insertar(c);
        return dao.buscarPorDni(dni);
    }
}