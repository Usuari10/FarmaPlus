package integration;

import dao.impl.ClienteDAOImpl;
import dao.impl.ProductoDAOImpl;
import dao.impl.UsuarioDAOImpl;
import dao.impl.VentaDAOImpl;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Pruebas de lectura contra la base de datos real de desarrollo. */
class DaoLecturaIT {

    @Test
    void consultasDeLecturaDevuelvenColecciones() {
        assertNotNull(new ClienteDAOImpl().listarTodos());
        assertNotNull(new ProductoDAOImpl().listarTodos());
        assertNotNull(new UsuarioDAOImpl().listarTodos());
        assertNotNull(new VentaDAOImpl().listarPorFecha(LocalDate.now(), LocalDate.now()));
    }
}
