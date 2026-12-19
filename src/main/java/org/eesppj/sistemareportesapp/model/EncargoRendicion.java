package org.eesppj.sistemareportesapp.model;

import java.util.List;


public record EncargoRendicion(EncargoInterno encargo, List<EncargoGasto> gastos) {
    public EncargoRendicion { gastos = List.copyOf(gastos); }
    public long totalGasto() { return gastos.stream().mapToLong(EncargoGasto::importe).sum(); }
    public long totalDJ() { return gastos.stream().filter(g -> g.tipo() == EncargoGasto.Tipo.DJ).mapToLong(EncargoGasto::importe).sum(); }
    public long saldo() { return encargo.recibido() - totalGasto(); }
    public long limiteDJ() { return encargo.recibido() / 10; }
    public long disponibleDJ() { return limiteDJ() - totalDJ(); }
}
