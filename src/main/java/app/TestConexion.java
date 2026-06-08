package app;

import config.ConexionBD;

import java.sql.Connection;

public class TestConexion {

    public static void main(String[] args) {
        Connection con = ConexionBD.conectar();

        if (con != null) {
            System.out.println("La conexión funciona correctamente.");
            ConexionBD.cerrar(con);
        } else {
            System.out.println("No se pudo conectar a la base de datos.");
        }
    }
}