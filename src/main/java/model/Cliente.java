package model;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import java.time.LocalDateTime;

public class Cliente {
    private int idCliente;
    private String tipoDocumento;
    private String apellido;
    private String direccion;
    private LocalDateTime fechaRegistro;
    private String estado;

    // JavaFX Properties (para TableView)
    private final StringProperty dni      = new SimpleStringProperty();
    private final StringProperty nombre   = new SimpleStringProperty();
    private final StringProperty telefono = new SimpleStringProperty();
    private final StringProperty correo   = new SimpleStringProperty(); // alias de email

    // ── Constructores ────────────────────────────────────────────────────────

    public Cliente() {}

    /** Constructor simple usado por el controller al crear desde formulario */
    public Cliente(String dni, String nombre, String telefono, String correo) {
        setDni(dni);
        setNombre(nombre);
        setTelefono(telefono);
        setCorreo(correo);
        this.tipoDocumento = "DNI";
        this.estado = "activo";
        // apellido vacío: el controller solo usa un campo "nombre"
        this.apellido = "";
    }

    /** Constructor completo usado por el DAO al cargar desde BD */
    public Cliente(int idCliente, String tipoDocumento, String nombre, String apellido,
                   String dni, String telefono, String email, String direccion, String estado) {
        this.idCliente = idCliente;
        this.tipoDocumento = tipoDocumento;
        setNombre(nombre);
        this.apellido = apellido;
        setDni(dni);
        setTelefono(telefono);
        setCorreo(email);
        this.direccion = direccion;
        this.estado = estado;
    }

    // ── JavaFX Properties ────────────────────────────────────────────────────

    public StringProperty dniProperty()      { return dni; }
    public StringProperty nombreProperty()   { return nombre; }
    public StringProperty telefonoProperty() { return telefono; }
    public StringProperty correoProperty()   { return correo; }

    // ── Getters y Setters normales ───────────────────────────────────────────

    public int getIdCliente()                        { return idCliente; }
    public void setIdCliente(int idCliente)          { this.idCliente = idCliente; }

    public String getTipoDocumento()                 { return tipoDocumento; }
    public void setTipoDocumento(String v)           { this.tipoDocumento = v; }

    public String getNombre()                        { return nombre.get(); }
    public void setNombre(String v)                  { nombre.set(v); }

    public String getApellido()                      { return apellido; }
    public void setApellido(String apellido)         { this.apellido = apellido; }

    public String getDni()                           { return dni.get(); }
    public void setDni(String v)                     { dni.set(v); }

    public String getTelefono()                      { return telefono.get(); }
    public void setTelefono(String v)                { telefono.set(v); }

    /** getEmail() y getCorreo() son equivalentes — el DAO usa getEmail() */
    public String getEmail()                         { return correo.get(); }
    public void setEmail(String v)                   { correo.set(v); }

    public String getCorreo()                        { return correo.get(); }
    public void setCorreo(String v)                  { correo.set(v); }

    public String getDireccion()                     { return direccion; }
    public void setDireccion(String direccion)       { this.direccion = direccion; }

    public LocalDateTime getFechaRegistro()          { return fechaRegistro; }
    public void setFechaRegistro(LocalDateTime v)    { this.fechaRegistro = v; }

    public String getEstado()                        { return estado; }
    public void setEstado(String estado)             { this.estado = estado; }

    public String getNombreCompleto() {
        String ap = apellido != null ? apellido : "";
        return ap.isBlank() ? getNombre() : getNombre() + " " + ap;
    }

    @Override
    public String toString() { return getNombreCompleto() + " - " + getDni(); }
}