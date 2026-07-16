package util;

import model.Usuario;

public final class Permisos {
    public static final String ADMIN = "ROLE_ADMIN";
    public static final String VENDEDOR = "ROLE_VENDEDOR";
    public static final String FARMACEUTICO = "ROLE_FARMACEUTICO";
    public static final String CAJERO = "ROLE_CAJERO";

    private Permisos() {}

    public static String rolActual() {
        Usuario usuario = DataStore.getInstance().getUsuarioActual();
        return usuario == null || usuario.getRol() == null ? VENDEDOR : usuario.getRol();
    }

    public static boolean esAdmin() { return ADMIN.equalsIgnoreCase(rolActual()); }
    public static boolean esFarmaceutico() { return FARMACEUTICO.equalsIgnoreCase(rolActual()); }
    public static boolean puedeGestionarProductos() { return esAdmin() || esFarmaceutico(); }
    public static boolean puedeGestionarCompras() { return esAdmin() || esFarmaceutico(); }
    public static boolean puedeValidarRecetas() { return esAdmin() || esFarmaceutico(); }
    public static boolean puedeAnularVentas() { return esAdmin(); }
    public static boolean puedeVerAuditoria() { return esAdmin(); }
    public static boolean puedeGestionarBackups() { return esAdmin(); }
    public static boolean puedeVerReportes() { return esAdmin() || FARMACEUTICO.equalsIgnoreCase(rolActual()); }
    public static boolean puedeUsarCaja() { return esAdmin() || CAJERO.equalsIgnoreCase(rolActual()) || VENDEDOR.equalsIgnoreCase(rolActual()); }

    public static void exigir(boolean permitido, String mensaje) {
        if (!permitido) throw new SecurityException(mensaje);
    }
}
