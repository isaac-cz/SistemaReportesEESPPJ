package org.eesppj.sistemareportesapp.service;

import org.eesppj.sistemareportesapp.dao.PeriodoDAO;
import org.eesppj.sistemareportesapp.model.Periodo;
import java.nio.file.*;
import java.util.Locale;

/** Antes del primer cierre mantiene las carpetas originales; luego utiliza la denominación. */
public final class RutasPeriodo {
    private RutasPeriodo() { }
    public static String validarNombre(String valor) {
        String n=valor==null?"":valor.trim();
        if(n.isEmpty() || n.length()>80 || n.matches(".*[\\\\/:*?\"<>|\\p{Cntrl}].*") || n.endsWith(".") || n.equals(".") || n.equals(".."))
            throw new IllegalArgumentException("Escriba una denominación de 1 a 80 caracteres, sin / \\ : * ? \" < > | ni punto final.");
        String base=n.split("\\.",2)[0].toUpperCase(Locale.ROOT);
        if(base.matches("CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9]") || n.equalsIgnoreCase("Reportes_PDF") || n.equalsIgnoreCase("Reportes_Excel") || n.equalsIgnoreCase("Backups") || n.startsWith("."))
            throw new IllegalArgumentException("Esta denominación está reservada. Elija otro nombre.");
        return n;
    }
    public static Path raiz() { return Path.of("").toAbsolutePath().normalize(); }
    public static Path carpeta(String nombre) {
        Path destino=raiz().resolve(validarNombre(nombre)).normalize();
        if(!destino.getParent().equals(raiz()) || Files.isSymbolicLink(destino))throw new IllegalArgumentException("Ruta de periodo no válida.");
        return destino;
    }
    public static Path base(Periodo periodo) { return periodo.inicial()?raiz():carpeta(periodo.nombre()); }
    public static Path pdf(int id) { return base(new PeriodoDAO().obtener(id)).resolve("Reportes_PDF"); }
    public static Path excelActual() { return base(new PeriodoDAO().activo()).resolve("Reportes_Excel"); }
    public static Path pdfActual() { return pdf(new PeriodoDAO().activo().id()); }
}
