package org.eesppj.sistemareportesapp.ui;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;

/** Abre archivos/carpetas existentes sin modificar su contenido. */
public final class ArchivosGenerados {
    private ArchivosGenerados() { }

    public static void abrir(File archivo) throws IOException {
        if (archivo == null || !archivo.exists())
            throw new IOException("No se encontró el archivo o carpeta: " + archivo);
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN))
            throw new IOException("El equipo no dispone de una aplicación para abrir este archivo o carpeta.");
        Desktop.getDesktop().open(archivo.getAbsoluteFile());
    }

    public static File carpeta(File archivo) throws IOException {
        if (archivo == null) throw new IOException("No se obtuvo la ruta del PDF generado.");
        File carpeta = archivo.getAbsoluteFile().getParentFile();
        if (carpeta == null || !carpeta.isDirectory())
            throw new IOException("No se encontró la carpeta del PDF: " + carpeta);
        return carpeta;
    }
}
