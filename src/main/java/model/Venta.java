package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import config.EmpresaConfig;
import javafx.beans.property.*;

    public class Venta {
        // Datos del pedido
        private int idPedido;
        private int idCliente;
        private String clienteNombre; // para mostrar
        private String fechaTexto; // solo para mostrar en reportes
        private int idUsuario;
        private LocalDateTime fechaPedido;
        private String estadoPedido; // pendiente | procesado | entregado | cancelado
        private String observaciones;

        // Datos del documento (boleta/factura)
        private int idBoleta;
        private String tipoDocumento; // boleta | factura
        private String serie;
        private int correlativo;
        private LocalDateTime fechaEmision;
        private BigDecimal descuento;
        private BigDecimal subtotal;
        private BigDecimal igv;
        private BigDecimal totalFinal;
        private String metodoPago; // efectivo | tarjeta | transferencia | yape | plin
        private String referencia;
        private String estadoPago; // pagado | pendiente | anulado

        // Solo para facturas
        private String rucCliente;
        private String razonSocial;
        private String clienteDocumento;
        private String vendedorNombre;

        // Detalle de items
        private List<DetalleVenta> detalles = new ArrayList<>();

        public Venta() {}

        /** Número de documento formateado: B001-00000001 */
        public String getNumeroDocumento() {
            if (serie == null || correlativo == 0) return String.valueOf(idPedido);
            return serie + "-" + String.format("%08d", correlativo);
        }

        public String getFolio() {
            if (serie != null && correlativo > 0) {
                return serie.substring(0, 3) + String.format("%06d", correlativo);
            }
            return String.valueOf(idPedido);
        }

        /** Calcula subtotal, IGV y total desde los detalles */
        public void calcularTotales() {
            BigDecimal sub = BigDecimal.ZERO;
            for (DetalleVenta d : detalles) {
                sub = sub.add(d.getSubtotal());
            }
            if (descuento == null) descuento = BigDecimal.ZERO;
            sub = sub.subtract(descuento);
            BigDecimal divisor = BigDecimal.ONE.add(EmpresaConfig.TASA_IGV);
            this.subtotal = sub.divide(divisor, 2, java.math.RoundingMode.HALF_UP);
            this.igv      = sub.subtract(this.subtotal).setScale(2, java.math.RoundingMode.HALF_UP);
            this.totalFinal = sub.setScale(2, java.math.RoundingMode.HALF_UP);
        }

        // Getters & Setters
        public int getIdPedido() { return idPedido; }
        public void setIdPedido(int idPedido) { this.idPedido = idPedido; }

        public int getIdCliente() { return idCliente; }
        public void setIdCliente(int idCliente) { this.idCliente = idCliente; }

        public String getClienteNombre() { return clienteNombre; }
        public void setClienteNombre(String clienteNombre) { this.clienteNombre = clienteNombre; }

        public String getFechaTexto() { return fechaTexto; }

        public int getIdUsuario() { return idUsuario; }
        public void setIdUsuario(int idUsuario) { this.idUsuario = idUsuario; }

        public LocalDateTime getFechaPedido() { return fechaPedido; }
        public void setFechaPedido(LocalDateTime fechaPedido) { this.fechaPedido = fechaPedido; }

        public String getEstadoPedido() { return estadoPedido; }
        public void setEstadoPedido(String estadoPedido) { this.estadoPedido = estadoPedido; }

        public String getObservaciones() { return observaciones; }
        public void setObservaciones(String observaciones) { this.observaciones = observaciones; }

        public int getIdBoleta() { return idBoleta; }
        public void setIdBoleta(int idBoleta) { this.idBoleta = idBoleta; }

        public String getTipoDocumento() { return tipoDocumento; }
        public void setTipoDocumento(String tipoDocumento) { this.tipoDocumento = tipoDocumento; }

        public String getSerie() { return serie; }
        public void setSerie(String serie) { this.serie = serie; }

        public int getCorrelativo() { return correlativo; }
        public void setCorrelativo(int correlativo) { this.correlativo = correlativo; }

        public LocalDateTime getFechaEmision() { return fechaEmision; }
        public void setFechaEmision(LocalDateTime fechaEmision) { this.fechaEmision = fechaEmision; }

        public BigDecimal getDescuento() { return descuento; }
        public void setDescuento(BigDecimal descuento) { this.descuento = descuento; }

        public BigDecimal getSubtotal() { return subtotal; }
        public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }

        public BigDecimal getIgv() { return igv; }
        public void setIgv(BigDecimal igv) { this.igv = igv; }

        public BigDecimal getTotalFinal() { return totalFinal; }
        public void setTotalFinal(BigDecimal totalFinal) { this.totalFinal = totalFinal; }

        public String getMetodoPago() { return metodoPago; }
        public void setMetodoPago(String metodoPago) { this.metodoPago = metodoPago; }

        public String getReferencia() { return referencia; }
        public void setReferencia(String referencia) { this.referencia = referencia; }

        public String getEstadoPago() { return estadoPago; }
        public void setEstadoPago(String estadoPago) { this.estadoPago = estadoPago; }

        public String getRucCliente() { return rucCliente; }
        public void setRucCliente(String rucCliente) { this.rucCliente = rucCliente; }

        public String getRazonSocial() { return razonSocial; }
        public void setRazonSocial(String razonSocial) { this.razonSocial = razonSocial; }

        public String getClienteDocumento() { return clienteDocumento; }
        public void setClienteDocumento(String clienteDocumento) { this.clienteDocumento = clienteDocumento; }

        public String getVendedorNombre() { return vendedorNombre; }
        public void setVendedorNombre(String vendedorNombre) { this.vendedorNombre = vendedorNombre; }

        public List<DetalleVenta> getDetalles() { return detalles; }
        public void setDetalles(List<DetalleVenta> detalles) { this.detalles = detalles; }

        // Constructor simple usado por ReportesController
        public Venta(String folio, String fecha, String cliente, double total, String estado) {
            this.serie = folio.contains("-") ? folio.split("-")[0] : folio;
            this.correlativo = folio.contains("-")
                    ? Integer.parseInt(folio.split("-")[1])
                    : 0;
            this.fechaTexto = fecha;
            this.clienteNombre = cliente;
            this.totalFinal = java.math.BigDecimal.valueOf(total);
            this.estadoPago = estado;
        }

        public StringProperty folioProperty()   { return new SimpleStringProperty(getNumeroDocumento()); }
        public StringProperty fechaProperty() {
            if (fechaTexto != null) return new SimpleStringProperty(fechaTexto);
            return new SimpleStringProperty(fechaEmision != null ? fechaEmision.toString() : "");
        }

        public StringProperty clienteProperty() { return new SimpleStringProperty(clienteNombre); }
        public DoubleProperty totalProperty()   {
        return new SimpleDoubleProperty(totalFinal != null ? totalFinal.doubleValue() : 0);
    }
    public StringProperty estadoProperty()  { return new SimpleStringProperty(estadoPago); }
}