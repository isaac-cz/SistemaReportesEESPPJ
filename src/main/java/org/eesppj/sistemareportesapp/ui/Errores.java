package org.eesppj.sistemareportesapp.ui;

import javafx.scene.control.Alert;
import java.nio.file.*;
import java.sql.SQLException;
import java.util.*;

/** Mensajes para el usuario, conservando la causa técnica en el registro. */
public final class Errores {
    private Errores() { }
    public static String mensaje(Throwable error) {
        var vistos = Collections.newSetFromMap(new IdentityHashMap<Throwable, Boolean>());
        List<Throwable> causas = new ArrayList<>();
        for (Throwable e = error; e != null && vistos.add(e); e = e.getCause()) causas.add(e);
        for (Throwable e : causas) {
            if (e instanceof AccessDeniedException)
                return "No se puede acceder al archivo o carpeta. Cierre los Excel o PDF abiertos y vuelva a intentar. Si continúa, revise los permisos de la carpeta.";
            if (e instanceof FileAlreadyExistsException)
                return "Ya existe un archivo o carpeta con ese nombre. No se sobrescribió; elija otro nombre.";
            if (e instanceof NoSuchFileException)
                return "No se encontró el archivo o carpeta necesario. Verifique que esté disponible y vuelva a intentar.";
            if (e instanceof FileSystemException f && f.getReason() != null
                    && f.getReason().toLowerCase(Locale.ROOT).matches(".*(used by another|being used|otro proceso|sharing violation).*"))
                return "Hay un archivo abierto en otra aplicación. Cierre los Excel o PDF del periodo y vuelva a intentar.";
            if (e instanceof SQLException) {
                String t = String.valueOf(e.getMessage()).toLowerCase(Locale.ROOT);
                if (t.contains("unique constraint")) return "El documento o registro ya existe. Corrija el dato duplicado.";
                if (t.contains("locked") || t.contains("busy")) return "La base de datos está ocupada. Cierre la otra instancia del sistema y vuelva a intentar.";
                if (t.contains("readonly")) return "No se puede guardar en la base de datos. Revise los permisos de la carpeta del sistema.";
                if (t.contains("foreign key")) return "El registro tiene datos relacionados. Revise sus documentos antes de eliminarlo.";
                if (t.contains("dni debe")) return "El DNI debe tener exactamente 8 dígitos numéricos.";
            }
        }
        for (int i = causas.size() - 1; i >= 0; i--) {
            Throwable e = causas.get(i);
            if (e instanceof IllegalArgumentException && e.getMessage() != null && !e.getMessage().isBlank()) return e.getMessage();
        }
        for (Throwable e : causas) if (!(e instanceof NullPointerException) && !(e instanceof SQLException)
                && !(e instanceof java.lang.reflect.InvocationTargetException) && !(e instanceof javafx.fxml.LoadException)
                && e.getMessage() != null && !e.getMessage().isBlank()) return e.getMessage();
        return "No se pudo completar la operación. Revise los datos y vuelva a intentar.";
    }
    public static void mostrar(String titulo, Throwable error) {
        if (error != null) error.printStackTrace();
        Alert aviso = Dialogos.alerta(Alert.AlertType.ERROR);
        aviso.setTitle(titulo); aviso.setHeaderText(null); aviso.setContentText(mensaje(error)); aviso.showAndWait();
    }
}
