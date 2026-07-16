package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CajaSesion {
    private int idCaja;
    private int idUsuarioApertura;
    private LocalDateTime fechaApertura;
    private LocalDateTime fechaCierre;
    private BigDecimal montoInicial = BigDecimal.ZERO;
    private BigDecimal ventas = BigDecimal.ZERO;
    private BigDecimal egresos = BigDecimal.ZERO;
    private BigDecimal montoContado;
    private BigDecimal diferencia;
    private String estado;

    public int getIdCaja() { return idCaja; }
    public void setIdCaja(int idCaja) { this.idCaja = idCaja; }
    public int getIdUsuarioApertura() { return idUsuarioApertura; }
    public void setIdUsuarioApertura(int idUsuarioApertura) { this.idUsuarioApertura = idUsuarioApertura; }
    public LocalDateTime getFechaApertura() { return fechaApertura; }
    public void setFechaApertura(LocalDateTime fechaApertura) { this.fechaApertura = fechaApertura; }
    public LocalDateTime getFechaCierre() { return fechaCierre; }
    public void setFechaCierre(LocalDateTime fechaCierre) { this.fechaCierre = fechaCierre; }
    public BigDecimal getMontoInicial() { return montoInicial; }
    public void setMontoInicial(BigDecimal montoInicial) { this.montoInicial = montoInicial; }
    public BigDecimal getVentas() { return ventas; }
    public void setVentas(BigDecimal ventas) { this.ventas = ventas; }
    public BigDecimal getEgresos() { return egresos; }
    public void setEgresos(BigDecimal egresos) { this.egresos = egresos; }
    public BigDecimal getMontoContado() { return montoContado; }
    public void setMontoContado(BigDecimal montoContado) { this.montoContado = montoContado; }
    public BigDecimal getDiferencia() { return diferencia; }
    public void setDiferencia(BigDecimal diferencia) { this.diferencia = diferencia; }
    public BigDecimal getMontoEsperado() {
        BigDecimal inicial = montoInicial == null ? BigDecimal.ZERO : montoInicial;
        BigDecimal ingresos = ventas == null ? BigDecimal.ZERO : ventas;
        BigDecimal salidas = egresos == null ? BigDecimal.ZERO : egresos;
        return inicial.add(ingresos).subtract(salidas);
    }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
