package org.eesppj.sistemareportesapp.service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/** Copia coherente SQLite incluso con WAL; la conexión de origen es de solo lectura. */
public final class BackupService {
    private BackupService() { }
    public static Path crear(Path origen, Path carpeta) throws Exception {
        Path base = origen.toAbsolutePath().normalize();
        if (!Files.isRegularFile(base)) throw new IllegalStateException("No se encontró la base de datos: " + base);
        Files.createDirectories(carpeta);
        String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS"));
        Path copia = carpeta.resolve("sistema_reportes_" + fecha + "_" + UUID.randomUUID().toString().substring(0, 8) + ".db")
                .toAbsolutePath().normalize();
        try (var conexion = DriverManager.getConnection("jdbc:sqlite:" + base.toUri() + "?mode=ro");
             var sentencia = conexion.createStatement()) {
            sentencia.execute("VACUUM INTO '" + copia.toString().replace("'", "''") + "'");
        }
        if (!Files.isRegularFile(copia) || Files.size(copia) == 0)
            throw new IllegalStateException("La copia de seguridad no se creó correctamente: " + copia);
        try (var conexion = DriverManager.getConnection("jdbc:sqlite:" + copia.toUri() + "?mode=ro");
             var sentencia = conexion.createStatement(); var resultado = sentencia.executeQuery("PRAGMA integrity_check")) {
            if (!resultado.next() || !"ok".equalsIgnoreCase(resultado.getString(1)))
                throw new IllegalStateException("La copia no superó la comprobación de integridad: " + copia);
        }
        return copia;
    }
}
