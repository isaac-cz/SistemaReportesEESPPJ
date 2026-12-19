package org.eesppj.sistemareportesapp.db;

import org.eesppj.sistemareportesapp.util.PasswordUtil;

import java.sql.*;

public class DatabaseManager {

    private static final String URL = "jdbc:sqlite:sistema_reportes.db";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL);
    }

    public static void inicializarBaseDeDatos() {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {


            stmt.execute("CREATE TABLE IF NOT EXISTS personal (id INTEGER PRIMARY KEY AUTOINCREMENT, dni TEXT NOT NULL CHECK(LENGTH(dni)=8 AND dni NOT GLOB '*[^0-9]*'), nombres_apellidos TEXT NOT NULL, centro_costo_oficina TEXT NOT NULL, anio_ingreso TEXT, situacion TEXT, tipo_contrato TEXT);");
            stmt.execute("CREATE TABLE IF NOT EXISTS inventario_articulos (id INTEGER PRIMARY KEY AUTOINCREMENT, descripcion TEXT NOT NULL, unidad_medida TEXT NOT NULL, marca TEXT, precio_unitario REAL, stock REAL DEFAULT 0);");
            stmt.execute("CREATE TABLE IF NOT EXISTS reportes (id INTEGER PRIMARY KEY AUTOINCREMENT, entregar_a TEXT, centro_costo TEXT, destino TEXT, justificacion TEXT, fecha TEXT);");
            stmt.execute("CREATE TABLE IF NOT EXISTS detalles_reporte (id INTEGER PRIMARY KEY AUTOINCREMENT, reporte_id INTEGER, articulo_id INTEGER, cant_solicitada TEXT, cant_despachada TEXT, precio REAL, total REAL, doc_fuente TEXT, FOREIGN KEY(reporte_id) REFERENCES reportes(id));");


            stmt.execute("CREATE TABLE IF NOT EXISTS proveedores_compra (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "ruc TEXT UNIQUE NOT NULL, " +
                    "senores TEXT NOT NULL, " +
                    "direccion TEXT, " +
                    "ciudad TEXT, " +
                    "telefono TEXT);");

            try { stmt.execute("ALTER TABLE personal ADD COLUMN anio_ingreso TEXT;"); } catch (SQLException e) {}
            try { stmt.execute("ALTER TABLE personal ADD COLUMN situacion TEXT;"); } catch (SQLException e) {}
            try { stmt.execute("ALTER TABLE personal ADD COLUMN tipo_contrato TEXT;"); } catch (SQLException e) {}
            try {
                stmt.execute("ALTER TABLE proveedores_compra ADD COLUMN ciudad TEXT;");
                System.out.println("Migración exitosa: Columna 'ciudad' añadida a proveedores_compra.");
            } catch (SQLException e) {

            }


            stmt.execute("CREATE TABLE IF NOT EXISTS credito_presupuestario (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "clasificador TEXT UNIQUE NOT NULL, " +
                    "descripcion TEXT NOT NULL);");


            stmt.execute("CREATE TABLE IF NOT EXISTS ordenes_compra (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "proveedor_id INTEGER, " +
                    "concepto TEXT, " +
                    "fecha TEXT, " +
                    "aplica_igv INTEGER, " +
                    "tipo_comprobante TEXT, " +
                    "numero_comprobante TEXT, " +
                    "tipo_emision TEXT, " +
                    "fecha_emision TEXT, " +
                    "sub_total REAL, " +
                    "igv REAL, " +
                    "total REAL, " +
                    "FOREIGN KEY(proveedor_id) REFERENCES proveedores_compra(id));");


            try {
                stmt.execute("ALTER TABLE ordenes_compra ADD COLUMN tipo_comprobante TEXT;");
                System.out.println("Migración exitosa: Columna 'tipo_comprobante' añadida a ordenes_compra.");
            } catch (SQLException e) {

            }
            try {
                stmt.execute("ALTER TABLE ordenes_compra ADD COLUMN fecha_emision TEXT;");
            } catch (SQLException e) {}
            try {
                stmt.execute("ALTER TABLE ordenes_compra ADD COLUMN numero_comprobante TEXT;");
                System.out.println("Migración exitosa: Columna 'numero_comprobante' añadida a ordenes_compra.");
            } catch (SQLException e) {

            }
            try {
                stmt.execute("ALTER TABLE ordenes_compra ADD COLUMN tipo_emision TEXT;");
                System.out.println("Migración exitosa: Columna 'tipo_emision' añadida a ordenes_compra.");
            } catch (SQLException e) {

            }

            stmt.execute("CREATE TABLE IF NOT EXISTS detalles_orden_compra (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "orden_id INTEGER, " +
                    "articulo_id INTEGER, " +
                    "cantidad REAL, " +
                    "precio_unitario REAL, " +
                    "total REAL, " +
                    "FOREIGN KEY(orden_id) REFERENCES ordenes_compra(id), " +
                    "FOREIGN KEY(articulo_id) REFERENCES inventario_articulos(id));");


            stmt.execute("CREATE TABLE IF NOT EXISTS ordenes_servicio (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "proveedor_id INTEGER, " +
                    "referencia TEXT, " +
                    "fecha TEXT, " +
                    "tipo_comprobante TEXT, " +
                    "aplica_retencion INTEGER, " +
                    "numero_comprobante TEXT, " +
                    "tipo_emision TEXT, " +
                    "fecha_emision TEXT, " +
                    "ppd TEXT, " +
                    "sub_total REAL, " +
                    "impuesto REAL, " +
                    "total REAL, " +
                    "FOREIGN KEY(proveedor_id) REFERENCES proveedores_compra(id));");


            try {
                stmt.execute("ALTER TABLE ordenes_servicio ADD COLUMN numero_comprobante TEXT;");
                System.out.println("Migración exitosa: Columna 'numero_comprobante' añadida a ordenes_servicio.");
            } catch (SQLException e) {

            }
            try {
                stmt.execute("ALTER TABLE ordenes_servicio ADD COLUMN ppd TEXT;");
            } catch (SQLException e) {}
            try {
                stmt.execute("ALTER TABLE ordenes_servicio ADD COLUMN fecha_emision TEXT;");
            } catch (SQLException e) {}
            try {
                stmt.execute("ALTER TABLE ordenes_servicio ADD COLUMN tipo_emision TEXT;");
                System.out.println("Migración exitosa: Columna 'tipo_emision' añadida a ordenes_servicio.");
            } catch (SQLException e) {

            }

            stmt.execute("CREATE TABLE IF NOT EXISTS detalles_orden_servicio (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "orden_id INTEGER, " +
                    "codigo TEXT, " +
                    "unidad_medida TEXT, " +
                    "descripcion TEXT, " +
                    "total REAL, " +
                    "FOREIGN KEY(orden_id) REFERENCES ordenes_servicio(id));");


            stmt.execute("CREATE TABLE IF NOT EXISTS usuarios (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "usuario TEXT UNIQUE NOT NULL, " +
                    "password_hash TEXT NOT NULL);");

            MigracionInventarioBanda.aplicar(conn);
            MigracionPatrimonio.aplicar(conn);
            MigracionClasificadoresOrden.aplicar(conn);
            MigracionPeriodos.aplicar(conn);
            FinanzasSchema.inicializar();
            EncargosSchema.inicializar();


            poblarCreditoPresupuestario(conn);

            poblarPersonal(conn);
            MigracionDniPersonal.aplicar(conn);


            poblarUsuarioPorDefecto(conn);

            System.out.println("Base de datos inicializada correctamente con las tablas de Órdenes de Compra.");

        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo inicializar la base de datos.", e);
        }
    }

    private static void poblarCreditoPresupuestario(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM credito_presupuestario")) {
            if (rs.next() && rs.getInt(1) == 0) {
                String insertSQL = "INSERT INTO credito_presupuestario (clasificador, descripcion) VALUES (?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(insertSQL)) {
                    String[][] clasificaciones = {
                            {"2.3.1.1.1.1", "ALIMENTOS Y BEBIDAS PARA CONSUMO HUMANO"},
                            {"2.3.1.2.1.1", "VESTUARIO, ACCESORIOS Y PRENDAS DIVERSAS"},
                            {"2.3.1.2.1.2", "TEXTILES Y ACABADOS TEXTILES"},
                            {"2.3.1.99.1.4", "SIMBOLOS, DISTINTIVOS Y CONDECORACIONES"},
                            {"2.3.1.99.1.99", "OTROS BIENES"},
                            {"2.3.2.1.2.1", "PASAJES Y GASTOS DE TRANSPORTE"},
                            {"2.3.2.1.2.2", "VIATICOS Y ASIGNACIONES POR COMISION DE SERVICIO"},
                            {"2.3.2.2.2.3", "SERVICIO DE INTERNET (incluido Telefono fijo)"},
                            {"2.3.2.2.4.3", "SERVICIOS DE IMAGEN INSTITUCIONAL"},
                            {"2.3.2.5.1.4", "DE MAQUINARIAS Y EQUIPO"},
                            {"2.3.2.7.11.6", "SERVICIO DE IMPRESIONES, ENCUADERNACION Y EMPASTADO"},
                            {"2.3.2.9.1.1", "LOCACION DE SERVICIO REALIZADOS POR PERSONA NATURAL"},
                            {"2.3.1.5.1.2", "PAPELERIA EN GENERAL, UTILES Y MATERIALES DE OFICINA"},
                            {"2.3.2.7.11.99", "SERVICIOS DIVERSOS"},
                            {"2.3.2.6.2.1", "CARGOS BANCARIOS"},
                            {"2.3.2.7.4.1", "ELABORACION DE PROGRAMAS INFORMATICOS"},
                            {"2.3.2.7.4.2", "PROCESAMIENTOS DE DATOS"},
                            {"2.3.1.5.1.1", "REPUESTOS Y ACCESORIOS"},
                            {"2.3.1.5.4.1", "ELECTRICIDAD, ILUMINACION Y ELECTRONICA"},
                            {"2.3.1.6.1.3", "DE CONSTRUCCION Y MAQUINAS"},
                            {"2.3.1.11.1.1", "PARA EDIFICIOS Y ESTRUCTURAS"},
                            {"2.6.3.2.1.1", "MAQUINAS Y EQUIPOS (Oficina)"},
                            {"2.6.3.2.1.2", "MOBILIARIO (para oficinas)"},
                            {"2.6.3.2.2.1", "MAQUINAS Y EQUIPOS (Educativos)"},
                            {"2.6.3.2.2.2", "MOBILIARIO (educativos)"},
                            {"2.6.3.2.3.1", "EQUIPOS COMPUTACIONALES Y PERIFERICOS"},
                            {"2.6.3.2.3.2", "EQUIPOS DE COMUNICACIONES PARA REDES INFORMATICAS"},
                            {"2.6.3.2.6.1", "EQUIPO DE CULTURA Y ARTE"},
                            {"2.6.3.2.9.99", "MAQUINARIAS, EQUIPOS Y MOBILIARIOS DE OTRAS INSTALACIONES"},
                            {"2.3.1.3.1.1", "COMBUSTIBLES Y CARBURANTES"},
                            {"2.3.1.11.1.4", "PARA MAQUINARIAS Y EQUIPOS"},
                            {"2.3.1.6.1.1", "DE VEHICULOS"},
                            {"2.3.2.4.2.1", "DE EDIFICACIONES, OFICINAS Y ESTRUCTURAS"},
                            {"2.3.2.4.6.1", "DE MOBILIARIO Y SIMILARES"},
                            {"2.3.2.4.7.1", "DE MAQUINARIAS Y EQUIPOS"},
                            {"2.3.2.7.14.98", "OTROS SERVICIOS TECNICOS Y PROFESIONALES POR PERSONAS NATURALES"},
                            {"2.3.1.5.3.1", "ASEO, LIMPIEZA Y TOCADOR"}
                    };
                    for (String[] fila : clasificaciones) {
                        pstmt.setString(1, fila[0]);
                        pstmt.setString(2, fila[1]);
                        pstmt.executeUpdate();
                    }
                }
                System.out.println("Créditos Presupuestarios cargados exitosamente.");
            }
        }
    }







    private static void poblarUsuarioPorDefecto(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM usuarios")) {
            if (rs.next() && rs.getInt(1) == 0) {
                String insertSQL = "INSERT INTO usuarios (usuario, password_hash) VALUES (?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(insertSQL)) {
                    pstmt.setString(1, "admin");
                    pstmt.setString(2, PasswordUtil.hash("admin123"));
                    pstmt.executeUpdate();
                }
                System.out.println("Usuario administrador por defecto creado (usuario: admin / contraseña: admin123).");
            }
        }
    }

    private static void poblarPersonal(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM personal")) {


            if (rs.next() && rs.getInt(1) == 0) {
                String insertSQL = "INSERT INTO personal (dni, nombres_apellidos, centro_costo_oficina, anio_ingreso, situacion, tipo_contrato) VALUES (?, ?, ?, ?, ?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(insertSQL)) {


                    String[][] datosPersonal = {
                            {"90000001", "PERSONA DEMO ALFA", "DIRECTOR GENERAL"},
                            {"90000002", "PERSONA DEMO BETA", "TESORERO"},
                            {"90000003", "PERSONA DEMO GAMMA", "SECRETARIO"},
                            {"90000004", "PERSONA DEMO DELTA", "DOCENTE ESTABLE"},
                            {"90000005", "PERSONA DEMO ÉPSILON", "OFICINISTA"},
                            {"90000006", "PERSONA DEMO ZETA", "AUX. DE BIBLIOTECA"},
                            {"90000007", "PERSONA DEMO ETA", "AUX. DE LABORATORIO"},
                            {"90000008", "PERSONA DEMO THETA", "CHOFER"},
                            {"90000009", "PERSONA DEMO IOTA", "DOCENTE CONTRATADO"},
                            {"90000010", "PERSONA DEMO KAPPA", "TRABAJADOR DE SERVICIO"},
                            {"90000011", "PERSONA DEMO LAMBDA", "COORD. AREA ACADM."},
                            {"90000012", "PERSONA DEMO MU", "TEC. ADM. II"}
                    };

                    for (String[] fila : datosPersonal) {
                        pstmt.setString(1, fila[0]);
                        pstmt.setString(2, fila[1]);
                        pstmt.setString(3, fila[2]);
                        pstmt.setString(4, "");
                        pstmt.setString(5, "");
                        pstmt.setString(6, "");
                        pstmt.executeUpdate();
                    }
                }
                System.out.println("Lista de personal cargada exitosamente con el nuevo formato.");
            }
        }
    }
}