PRAGMA foreign_keys=OFF;
BEGIN TRANSACTION;
CREATE TABLE personal (id INTEGER PRIMARY KEY AUTOINCREMENT, dni TEXT, nombres_apellidos TEXT NOT NULL, centro_costo_oficina TEXT NOT NULL, anio_ingreso TEXT, situacion TEXT, tipo_contrato TEXT, oficina TEXT NOT NULL DEFAULT '');
CREATE TABLE inventario_articulos (id INTEGER PRIMARY KEY AUTOINCREMENT, descripcion TEXT NOT NULL, unidad_medida TEXT NOT NULL, marca TEXT, precio_unitario REAL, stock REAL DEFAULT 0);
CREATE TABLE reportes (id INTEGER PRIMARY KEY AUTOINCREMENT, entregar_a TEXT, centro_costo TEXT, destino TEXT, justificacion TEXT, fecha TEXT, periodo_id INTEGER NOT NULL DEFAULT 1 REFERENCES periodos(id), numero INTEGER);
CREATE TABLE detalles_reporte (id INTEGER PRIMARY KEY AUTOINCREMENT, reporte_id INTEGER, articulo_id INTEGER, cant_solicitada TEXT, cant_despachada TEXT, precio REAL, total REAL, doc_fuente TEXT, FOREIGN KEY(reporte_id) REFERENCES reportes(id));
CREATE TABLE proveedores_compra (id INTEGER PRIMARY KEY AUTOINCREMENT, ruc TEXT UNIQUE NOT NULL, senores TEXT NOT NULL, direccion TEXT, ciudad TEXT, telefono TEXT);
CREATE TABLE credito_presupuestario (id INTEGER PRIMARY KEY AUTOINCREMENT, clasificador TEXT UNIQUE NOT NULL, descripcion TEXT NOT NULL);
CREATE TABLE ordenes_compra (id INTEGER PRIMARY KEY AUTOINCREMENT, proveedor_id INTEGER, concepto TEXT, fecha TEXT, aplica_igv INTEGER, tipo_comprobante TEXT, numero_comprobante TEXT, tipo_emision TEXT, fecha_emision TEXT, sub_total REAL, igv REAL, total REAL, periodo_id INTEGER NOT NULL DEFAULT 1 REFERENCES periodos(id), numero INTEGER, FOREIGN KEY(proveedor_id) REFERENCES proveedores_compra(id));
CREATE TABLE detalles_orden_compra (id INTEGER PRIMARY KEY AUTOINCREMENT, orden_id INTEGER, articulo_id INTEGER, cantidad REAL, precio_unitario REAL, total REAL, FOREIGN KEY(orden_id) REFERENCES ordenes_compra(id), FOREIGN KEY(articulo_id) REFERENCES inventario_articulos(id));
CREATE TABLE ordenes_servicio (id INTEGER PRIMARY KEY AUTOINCREMENT, proveedor_id INTEGER, referencia TEXT, fecha TEXT, tipo_comprobante TEXT, aplica_retencion INTEGER, numero_comprobante TEXT, tipo_emision TEXT, fecha_emision TEXT, ppd TEXT, sub_total REAL, impuesto REAL, total REAL, periodo_id INTEGER NOT NULL DEFAULT 1 REFERENCES periodos(id), numero INTEGER, FOREIGN KEY(proveedor_id) REFERENCES proveedores_compra(id));
CREATE TABLE detalles_orden_servicio (id INTEGER PRIMARY KEY AUTOINCREMENT, orden_id INTEGER, codigo TEXT, unidad_medida TEXT, descripcion TEXT, total REAL, FOREIGN KEY(orden_id) REFERENCES ordenes_servicio(id));
CREATE TABLE usuarios (id INTEGER PRIMARY KEY AUTOINCREMENT, usuario TEXT UNIQUE NOT NULL, password_hash TEXT NOT NULL);
CREATE TABLE inventario_banda_sinfonica (id INTEGER PRIMARY KEY AUTOINCREMENT, cantidad TEXT, detalle TEXT, observaciones TEXT);
CREATE TABLE patrimonio_oficinas(id INTEGER PRIMARY KEY AUTOINCREMENT,nombre TEXT NOT NULL UNIQUE COLLATE NOCASE);
CREATE TABLE patrimonio_bienes(id INTEGER PRIMARY KEY AUTOINCREMENT,oficina_id INTEGER NOT NULL REFERENCES patrimonio_oficinas(id),codigo TEXT,denominacion TEXT,marca TEXT,modelo TEXT,color TEXT,serie TEXT,dimensiones TEXT,situacion TEXT,estado TEXT,observaciones TEXT,procedimiento TEXT,otros TEXT,huella_importacion TEXT UNIQUE);
CREATE TABLE patrimonio_migraciones(clave TEXT PRIMARY KEY);
CREATE TABLE clasificadores_orden_compra (orden_id INTEGER NOT NULL, fila INTEGER NOT NULL CHECK(fila >= 0), clasificador TEXT NOT NULL, descripcion TEXT, PRIMARY KEY(orden_id, fila), FOREIGN KEY(orden_id) REFERENCES ordenes_compra(id));
CREATE TABLE clasificadores_orden_servicio (orden_id INTEGER NOT NULL, fila INTEGER NOT NULL CHECK(fila >= 0), clasificador TEXT NOT NULL, descripcion TEXT, PRIMARY KEY(orden_id, fila), FOREIGN KEY(orden_id) REFERENCES ordenes_servicio(id));
CREATE TABLE periodos (id INTEGER PRIMARY KEY AUTOINCREMENT, nombre TEXT COLLATE NOCASE UNIQUE, activo INTEGER NOT NULL DEFAULT 0 CHECK(activo IN (0,1)), cerrado TEXT);
CREATE TABLE caja_chica_gastos (id INTEGER PRIMARY KEY AUTOINCREMENT, periodo_id INTEGER, indicador TEXT NOT NULL, clasificador TEXT, situacion TEXT, proveedor_id INTEGER, tipo_comprobante TEXT, naturaleza_comprobante TEXT, numero_comprobante TEXT, fecha_emision TEXT, descripcion TEXT, op_gravada REAL DEFAULT 0, igv REAL DEFAULT 0, importe_total REAL NOT NULL, es_declaracion_jurada INTEGER DEFAULT 0, dj_dni TEXT, dj_nombres TEXT, fecha_registro TEXT, dj_personal_id INTEGER, dj_cargo TEXT NOT NULL DEFAULT '', dj_oficina TEXT NOT NULL DEFAULT '', FOREIGN KEY(periodo_id) REFERENCES caja_chica_periodos(id), FOREIGN KEY(proveedor_id) REFERENCES proveedores_caja_chica(id));
CREATE TABLE caja_chica_indicadores (id INTEGER PRIMARY KEY AUTOINCREMENT, codigo TEXT UNIQUE, descripcion TEXT);
CREATE TABLE caja_chica_periodos (id INTEGER PRIMARY KEY AUTOINCREMENT, periodo TEXT UNIQUE NOT NULL, monto_apertura REAL NOT NULL, responsable TEXT NOT NULL, documento_encargo TEXT NOT NULL, fecha_emision TEXT NOT NULL, estado TEXT NOT NULL, total_gastado REAL DEFAULT 0, saldo_actual REAL DEFAULT 0, fecha_cierre TEXT, observaciones_cierre TEXT, fecha_reapertura TEXT, fecha_nuevo_cierre TEXT);
CREATE TABLE caja_chica_reposiciones ( id INTEGER PRIMARY KEY AUTOINCREMENT, periodo_id INTEGER NOT NULL, cheque_rendicion TEXT, tipo_pago TEXT NOT NULL, numero_operacion TEXT, numero_comprobante TEXT, fecha_reposicion TEXT NOT NULL, monto REAL NOT NULL, observaciones TEXT, FOREIGN KEY(periodo_id) REFERENCES caja_chica_periodos(id));
CREATE TABLE proveedores_caja_chica (id INTEGER PRIMARY KEY AUTOINCREMENT, ruc TEXT UNIQUE NOT NULL, senores TEXT NOT NULL, direccion TEXT, ciudad TEXT, telefono TEXT);
CREATE TABLE encargos_internos (
 id INTEGER PRIMARY KEY AUTOINCREMENT,
 personal_id INTEGER NOT NULL,
 responsable TEXT NOT NULL CHECK(length(trim(responsable))>0),
 dni TEXT NOT NULL CHECK(length(dni)=8 AND dni NOT GLOB '*[^0-9]*'),
 cargo TEXT NOT NULL CHECK(length(trim(cargo))>0), oficina TEXT NOT NULL DEFAULT '',
 actividad TEXT NOT NULL CHECK(length(trim(actividad))>0), fecha_actividad TEXT NOT NULL,
 recibido_centimos INTEGER NOT NULL CHECK(recibido_centimos>0 AND recibido_centimos<=99999999999),
 fecha_apertura TEXT NOT NULL, fecha_rendicion TEXT NOT NULL,
 documento TEXT NOT NULL DEFAULT '', estado TEXT NOT NULL CHECK(estado IN ('ABIERTO','CERRADO'))
);
CREATE TABLE encargos_internos_gastos (
 id INTEGER PRIMARY KEY AUTOINCREMENT,
 encargo_id INTEGER NOT NULL REFERENCES encargos_internos(id) ON DELETE RESTRICT,
 tipo_registro TEXT NOT NULL CHECK(tipo_registro IN ('COMPROBANTE','DJ')),
 comprobante TEXT NOT NULL DEFAULT '', naturaleza TEXT NOT NULL DEFAULT '', numero TEXT NOT NULL DEFAULT '',
 fecha TEXT NOT NULL, fecha_registro TEXT NOT NULL,
 proveedor_documento TEXT NOT NULL DEFAULT '', proveedor TEXT NOT NULL DEFAULT '',
 descripcion TEXT NOT NULL CHECK(length(trim(descripcion))>0),
 gravada_centimos INTEGER NOT NULL DEFAULT 0 CHECK(gravada_centimos>=0),
 igv_centimos INTEGER NOT NULL DEFAULT 0 CHECK(igv_centimos>=0),
 importe_centimos INTEGER NOT NULL CHECK(importe_centimos>0 AND importe_centimos<=99999999999),
 observaciones TEXT NOT NULL DEFAULT '', situacion TEXT NOT NULL DEFAULT 'RENDIDO', tipo_gasto TEXT NOT NULL DEFAULT '',
 CHECK((tipo_registro='DJ' AND comprobante='' AND naturaleza='' AND numero='' AND proveedor='' AND proveedor_documento='' AND gravada_centimos=0 AND igv_centimos=0)
 OR (tipo_registro='COMPROBANTE' AND comprobante IN ('Factura','Boleta de Venta','Recibo por Honorarios','Ticket autorizado') AND naturaleza IN ('FÍSICO','ELECTRÓNICO')
 AND length(trim(numero))>0 AND length(trim(proveedor))>0 AND observaciones='' AND gravada_centimos+igv_centimos=importe_centimos))
);
INSERT INTO personal (id,dni,nombres_apellidos,centro_costo_oficina,anio_ingreso,situacion,tipo_contrato,oficina) VALUES (1,'90000001','PERSONA DEMO ALFA','DIRECTOR GENERAL','2020','ACTIVO','NOMBRADO','DIRECCIÓN');
INSERT INTO personal (id,dni,nombres_apellidos,centro_costo_oficina,anio_ingreso,situacion,tipo_contrato,oficina) VALUES (2,'90000002','PERSONA DEMO BETA','TESORERO','2021','ACTIVO','CONTRATADO','TESORERÍA');
INSERT INTO personal (id,dni,nombres_apellidos,centro_costo_oficina,anio_ingreso,situacion,tipo_contrato,oficina) VALUES (3,'90000003','PERSONA DEMO GAMMA','SECRETARIO','2022','ACTIVO','NOMBRADO','SECRETARÍA');
INSERT INTO personal (id,dni,nombres_apellidos,centro_costo_oficina,anio_ingreso,situacion,tipo_contrato,oficina) VALUES (4,'90000004','PERSONA DEMO DELTA','DOCENTE ESTABLE','2023','ACTIVO','CONTRATADO','FORMACIÓN ACADÉMICA');
INSERT INTO personal (id,dni,nombres_apellidos,centro_costo_oficina,anio_ingreso,situacion,tipo_contrato,oficina) VALUES (5,'90000005','PERSONA DEMO ÉPSILON','OFICINISTA','2024','ACTIVO','NOMBRADO','ADMINISTRACIÓN');
INSERT INTO personal (id,dni,nombres_apellidos,centro_costo_oficina,anio_ingreso,situacion,tipo_contrato,oficina) VALUES (6,'90000006','PERSONA DEMO ZETA','AUX. DE BIBLIOTECA','2025','ACTIVO','CONTRATADO','BIBLIOTECA');
INSERT INTO personal (id,dni,nombres_apellidos,centro_costo_oficina,anio_ingreso,situacion,tipo_contrato,oficina) VALUES (7,'90000007','PERSONA DEMO ETA','AUX. DE LABORATORIO','2020','ACTIVO','NOMBRADO','LABORATORIO');
INSERT INTO personal (id,dni,nombres_apellidos,centro_costo_oficina,anio_ingreso,situacion,tipo_contrato,oficina) VALUES (8,'90000008','PERSONA DEMO THETA','CHOFER','2021','ACTIVO','CONTRATADO','TRANSPORTE');
INSERT INTO personal (id,dni,nombres_apellidos,centro_costo_oficina,anio_ingreso,situacion,tipo_contrato,oficina) VALUES (9,'90000009','PERSONA DEMO IOTA','DOCENTE CONTRATADO','2022','ACTIVO','NOMBRADO','FORMACIÓN ACADÉMICA');
INSERT INTO personal (id,dni,nombres_apellidos,centro_costo_oficina,anio_ingreso,situacion,tipo_contrato,oficina) VALUES (10,'90000010','PERSONA DEMO KAPPA','TRABAJADOR DE SERVICIO','2023','ACTIVO','CONTRATADO','SERVICIOS GENERALES');
INSERT INTO personal (id,dni,nombres_apellidos,centro_costo_oficina,anio_ingreso,situacion,tipo_contrato,oficina) VALUES (11,'90000011','PERSONA DEMO LAMBDA','COORD. AREA ACADM.','2024','ACTIVO','NOMBRADO','FORMACIÓN ACADÉMICA');
INSERT INTO personal (id,dni,nombres_apellidos,centro_costo_oficina,anio_ingreso,situacion,tipo_contrato,oficina) VALUES (12,'90000012','PERSONA DEMO MU','TEC. ADM. II','2025','ACTIVO','CONTRATADO','ADMINISTRACIÓN');
INSERT INTO inventario_articulos (id,descripcion,unidad_medida,marca,precio_unitario,stock) VALUES (1,'Papel bond A4 DEMO','PAQUETE','DEMO',20,8);
INSERT INTO inventario_articulos (id,descripcion,unidad_medida,marca,precio_unitario,stock) VALUES (2,'Lapicero azul DEMO','UNIDAD','DEMO',2,18);
INSERT INTO inventario_articulos (id,descripcion,unidad_medida,marca,precio_unitario,stock) VALUES (3,'Archivador DEMO','UNIDAD','DEMO',10,28);
INSERT INTO inventario_articulos (id,descripcion,unidad_medida,marca,precio_unitario,stock) VALUES (4,'Tóner DEMO','UNIDAD','DEMO',150,38);
INSERT INTO inventario_articulos (id,descripcion,unidad_medida,marca,precio_unitario,stock) VALUES (5,'Alcohol de limpieza DEMO','LITRO','DEMO',12,50);
INSERT INTO inventario_articulos (id,descripcion,unidad_medida,marca,precio_unitario,stock) VALUES (6,'Cuaderno DEMO','UNIDAD','DEMO',8,90);
INSERT INTO inventario_articulos (id,descripcion,unidad_medida,marca,precio_unitario,stock) VALUES (7,'Cable USB DEMO','UNIDAD','DEMO',15,40);
INSERT INTO inventario_articulos (id,descripcion,unidad_medida,marca,precio_unitario,stock) VALUES (8,'Carpeta DEMO','UNIDAD','DEMO',3,150);
INSERT INTO reportes (id,entregar_a,centro_costo,destino,justificacion,fecha,periodo_id,numero) VALUES (1,'PERSONA DEMO BETA','TESORERÍA','TESORERÍA','Entrega simulada para pruebas','2026-12-11',1,1);
INSERT INTO reportes (id,entregar_a,centro_costo,destino,justificacion,fecha,periodo_id,numero) VALUES (2,'PERSONA DEMO GAMMA','SECRETARÍA','SECRETARÍA','Entrega simulada para pruebas','2026-12-12',1,2);
INSERT INTO reportes (id,entregar_a,centro_costo,destino,justificacion,fecha,periodo_id,numero) VALUES (3,'PERSONA DEMO DELTA','FORMACIÓN ACADÉMICA','FORMACIÓN ACADÉMICA','Entrega simulada para pruebas','2026-12-13',1,3);
INSERT INTO reportes (id,entregar_a,centro_costo,destino,justificacion,fecha,periodo_id,numero) VALUES (4,'PERSONA DEMO ÉPSILON','ADMINISTRACIÓN','ADMINISTRACIÓN','Entrega simulada para pruebas','2026-12-14',1,4);
INSERT INTO detalles_reporte (id,reporte_id,articulo_id,cant_solicitada,cant_despachada,precio,total,doc_fuente) VALUES (1,1,1,'2','2',20,40,'DEMO-OC-1');
INSERT INTO detalles_reporte (id,reporte_id,articulo_id,cant_solicitada,cant_despachada,precio,total,doc_fuente) VALUES (2,2,2,'2','2',2,4,'DEMO-OC-2');
INSERT INTO detalles_reporte (id,reporte_id,articulo_id,cant_solicitada,cant_despachada,precio,total,doc_fuente) VALUES (3,3,3,'2','2',10,20,'DEMO-OC-3');
INSERT INTO detalles_reporte (id,reporte_id,articulo_id,cant_solicitada,cant_despachada,precio,total,doc_fuente) VALUES (4,4,4,'2','2',150,300,'DEMO-OC-4');
INSERT INTO proveedores_compra (id,ruc,senores,direccion,ciudad,telefono) VALUES (1,'20900000000','SUMINISTROS DEMO ALFA S.A.C.','AVENIDA DE PRUEBA 100','CIUDAD DEMO','');
INSERT INTO proveedores_compra (id,ruc,senores,direccion,ciudad,telefono) VALUES (2,'20900000001','SERVICIOS DEMO BETA S.A.C.','AVENIDA DE PRUEBA 101','CIUDAD DEMO','');
INSERT INTO proveedores_compra (id,ruc,senores,direccion,ciudad,telefono) VALUES (3,'20900000002','LIBRERÍA DEMO GAMMA S.A.C.','AVENIDA DE PRUEBA 102','CIUDAD DEMO','');
INSERT INTO proveedores_compra (id,ruc,senores,direccion,ciudad,telefono) VALUES (4,'20900000003','MANTENIMIENTO DEMO DELTA S.A.C.','AVENIDA DE PRUEBA 103','CIUDAD DEMO','');
INSERT INTO proveedores_compra (id,ruc,senores,direccion,ciudad,telefono) VALUES (5,'20900000004','TRANSPORTES DEMO ÉPSILON S.A.C.','AVENIDA DE PRUEBA 104','CIUDAD DEMO','');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (1,'2.3.1.1.1.1','ALIMENTOS Y BEBIDAS PARA CONSUMO HUMANO');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (2,'2.3.1.2.1.1','VESTUARIO, ACCESORIOS Y PRENDAS DIVERSAS');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (3,'2.3.1.2.1.2','TEXTILES Y ACABADOS TEXTILES');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (4,'2.3.1.99.1.4','SIMBOLOS, DISTINTIVOS Y CONDECORACIONES');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (5,'2.3.1.99.1.99','OTROS BIENES');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (6,'2.3.2.1.2.1','PASAJES Y GASTOS DE TRANSPORTE');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (7,'2.3.2.1.2.2','VIATICOS Y ASIGNACIONES POR COMISION DE SERVICIO');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (8,'2.3.2.2.2.3','SERVICIO DE INTERNET (incluido Telefono fijo)');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (9,'2.3.2.2.4.3','SERVICIOS DE IMAGEN INSTITUCIONAL');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (10,'2.3.2.5.1.4','DE MAQUINARIAS Y EQUIPO');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (11,'2.3.2.7.11.6','SERVICIO DE IMPRESIONES, ENCUADERNACION Y EMPASTADO');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (12,'2.3.2.9.1.1','LOCACION DE SERVICIO REALIZADOS POR PERSONA NATURAL');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (13,'2.3.1.5.1.2','PAPELERIA EN GENERAL, UTILES Y MATERIALES DE OFICINA');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (14,'2.3.2.7.11.99','SERVICIOS DIVERSOS');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (15,'2.3.2.6.2.1','CARGOS BANCARIOS');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (16,'2.3.2.7.4.1','ELABORACION DE PROGRAMAS INFORMATICOS');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (17,'2.3.2.7.4.2','PROCESAMIENTOS DE DATOS');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (18,'2.3.1.5.1.1','REPUESTOS Y ACCESORIOS');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (19,'2.3.1.5.4.1','ELECTRICIDAD, ILUMINACION Y ELECTRONICA');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (20,'2.3.1.6.1.3','DE CONSTRUCCION Y MAQUINAS');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (21,'2.3.1.11.1.1','PARA EDIFICIOS Y ESTRUCTURAS');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (22,'2.6.3.2.1.1','MAQUINAS Y EQUIPOS (Oficina)');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (23,'2.6.3.2.1.2','MOBILIARIO (para oficinas)');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (24,'2.6.3.2.2.1','MAQUINAS Y EQUIPOS (Educativos)');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (25,'2.6.3.2.2.2','MOBILIARIO (educativos)');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (26,'2.6.3.2.3.1','EQUIPOS COMPUTACIONALES Y PERIFERICOS');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (27,'2.6.3.2.3.2','EQUIPOS DE COMUNICACIONES PARA REDES INFORMATICAS');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (28,'2.6.3.2.6.1','EQUIPO DE CULTURA Y ARTE');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (29,'2.6.3.2.9.99','MAQUINARIAS, EQUIPOS Y MOBILIARIOS DE OTRAS INSTALACIONES');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (30,'2.3.1.3.1.1','COMBUSTIBLES Y CARBURANTES');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (31,'2.3.1.11.1.4','PARA MAQUINARIAS Y EQUIPOS');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (32,'2.3.1.6.1.1','DE VEHICULOS');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (33,'2.3.2.4.2.1','DE EDIFICACIONES, OFICINAS Y ESTRUCTURAS');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (34,'2.3.2.4.6.1','DE MOBILIARIO Y SIMILARES');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (35,'2.3.2.4.7.1','DE MAQUINARIAS Y EQUIPOS');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (36,'2.3.2.7.14.98','OTROS SERVICIOS TECNICOS Y PROFESIONALES POR PERSONAS NATURALES');
INSERT INTO credito_presupuestario (id,clasificador,descripcion) VALUES (37,'2.3.1.5.3.1','ASEO, LIMPIEZA Y TOCADOR');
INSERT INTO ordenes_compra (id,proveedor_id,concepto,fecha,aplica_igv,tipo_comprobante,numero_comprobante,tipo_emision,fecha_emision,sub_total,igv,total,periodo_id,numero) VALUES (1,2,'Compra simulada de Papel bond A4 DEMO','2026-12-02',1,'FACTURA','DEMO-F001-1','ELECTRONICO','2026-12-02',200,36,236,1,1);
INSERT INTO ordenes_compra (id,proveedor_id,concepto,fecha,aplica_igv,tipo_comprobante,numero_comprobante,tipo_emision,fecha_emision,sub_total,igv,total,periodo_id,numero) VALUES (2,3,'Compra simulada de Lapicero azul DEMO','2026-12-03',1,'FACTURA','DEMO-F001-2','ELECTRONICO','2026-12-03',40,7.2,47.2,1,2);
INSERT INTO ordenes_compra (id,proveedor_id,concepto,fecha,aplica_igv,tipo_comprobante,numero_comprobante,tipo_emision,fecha_emision,sub_total,igv,total,periodo_id,numero) VALUES (3,1,'Compra simulada de Archivador DEMO','2026-12-04',1,'FACTURA','DEMO-F001-3','ELECTRONICO','2026-12-04',300,54,354,1,3);
INSERT INTO ordenes_compra (id,proveedor_id,concepto,fecha,aplica_igv,tipo_comprobante,numero_comprobante,tipo_emision,fecha_emision,sub_total,igv,total,periodo_id,numero) VALUES (4,2,'Compra simulada de Tóner DEMO','2026-12-05',1,'FACTURA','DEMO-F001-4','ELECTRONICO','2026-12-05',6000,1080,7080,1,4);
INSERT INTO detalles_orden_compra (id,orden_id,articulo_id,cantidad,precio_unitario,total) VALUES (1,1,1,10,20,200);
INSERT INTO detalles_orden_compra (id,orden_id,articulo_id,cantidad,precio_unitario,total) VALUES (2,2,2,20,2,40);
INSERT INTO detalles_orden_compra (id,orden_id,articulo_id,cantidad,precio_unitario,total) VALUES (3,3,3,30,10,300);
INSERT INTO detalles_orden_compra (id,orden_id,articulo_id,cantidad,precio_unitario,total) VALUES (4,4,4,40,150,6000);
INSERT INTO ordenes_servicio (id,proveedor_id,referencia,fecha,tipo_comprobante,aplica_retencion,numero_comprobante,tipo_emision,fecha_emision,ppd,sub_total,impuesto,total,periodo_id,numero) VALUES (1,2,'Mantenimiento preventivo de equipos DEMO','2026-12-05','RECIBO POR HONORARIOS',0,'DEMO-E001-1','ELECTRONICO','2026-12-05','NO',250,0,250,1,1);
INSERT INTO ordenes_servicio (id,proveedor_id,referencia,fecha,tipo_comprobante,aplica_retencion,numero_comprobante,tipo_emision,fecha_emision,ppd,sub_total,impuesto,total,periodo_id,numero) VALUES (2,2,'Impresión de material de capacitación DEMO','2026-12-06','RECIBO POR HONORARIOS',0,'DEMO-E001-2','ELECTRONICO','2026-12-06','NO',500,0,500,1,2);
INSERT INTO ordenes_servicio (id,proveedor_id,referencia,fecha,tipo_comprobante,aplica_retencion,numero_comprobante,tipo_emision,fecha_emision,ppd,sub_total,impuesto,total,periodo_id,numero) VALUES (3,2,'Soporte técnico de laboratorio DEMO','2026-12-07','RECIBO POR HONORARIOS',0,'DEMO-E001-3','ELECTRONICO','2026-12-07','NO',750,0,750,1,3);
INSERT INTO detalles_orden_servicio (id,orden_id,codigo,unidad_medida,descripcion,total) VALUES (1,1,'DEMO-SRV-1','SERVICIO','Mantenimiento preventivo de equipos DEMO',250);
INSERT INTO detalles_orden_servicio (id,orden_id,codigo,unidad_medida,descripcion,total) VALUES (2,2,'DEMO-SRV-2','SERVICIO','Impresión de material de capacitación DEMO',500);
INSERT INTO detalles_orden_servicio (id,orden_id,codigo,unidad_medida,descripcion,total) VALUES (3,3,'DEMO-SRV-3','SERVICIO','Soporte técnico de laboratorio DEMO',750);
INSERT INTO usuarios (id,usuario,password_hash) VALUES (1,'admin','240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9');
INSERT INTO inventario_banda_sinfonica (id,cantidad,detalle,observaciones) VALUES (1,'2','Trompeta DEMO','Instrumento simulado para pruebas');
INSERT INTO inventario_banda_sinfonica (id,cantidad,detalle,observaciones) VALUES (2,'3','Trombón DEMO','Instrumento simulado para pruebas');
INSERT INTO inventario_banda_sinfonica (id,cantidad,detalle,observaciones) VALUES (3,'4','Clarinete DEMO','Instrumento simulado para pruebas');
INSERT INTO inventario_banda_sinfonica (id,cantidad,detalle,observaciones) VALUES (4,'5','Saxofón DEMO','Instrumento simulado para pruebas');
INSERT INTO inventario_banda_sinfonica (id,cantidad,detalle,observaciones) VALUES (5,'6','Tambor DEMO','Instrumento simulado para pruebas');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (1,'AUDITORIO');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (2,'AULA SOCIALES');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (3,'COMEDOR');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (4,'DIRECCIÓN ADMINISTRATIVA');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (5,'EDUCACIÓN FÍSICA');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (6,'PASILLOS U EXTERIORES DEL 1er al 3er Piso');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (7,'UNIDAD DE FORMACIÓN CONTINUA');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (8,'ALMACÉN-GUARDIANÍA');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (9,'GUARDIANÍA - VIGILANCIA');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (10,'LABORATORIO');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (11,'OFICINA DE COORDINADORES (Inicial)');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (12,'SALA DE GRADOS');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (13,'PRIMARIA VII');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (14,'SALA DE PROFESORES');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (15,'SECRETARÍA ACADÉMICA');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (16,'SECRETARÍA GENERAL');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (17,'SERVICIO SOCIAL');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (18,'TALLER DE EDUCACIÓN INICIAL');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (19,'TALLER SOCIALES');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (20,'TESORERÍA');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (21,'UNIDAD ACADÉMICA');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (22,'UNIDAD DE ABASTECIMIENTO Y ALMACÉN');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (23,'UNIDAD DE INVESTIGACIÓN');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (24,'DIRECCIÓN GENERAL');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (25,'JEFATURA - DEPARTAMENTO DE EDUCACIÓN');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (26,'BIBLIOTECA');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (27,'TALLER DE MATEMÁTICAS');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (28,'AULA 1');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (29,'AULA 2');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (30,'AULA 3 - TALLER DE COMUNICACIÓN');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (31,'AULA 4');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (32,'AULA 5');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (33,'AULA 6');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (34,'AULA 7');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (35,'AULA 8 - INICIAL');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (36,'AULA 9 - INICIAL VI');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (37,'AULA 10');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (38,'AULA 11 - 2do PISO');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (39,'AULA 12');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (40,'AULA 15');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (41,'AULA 16');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (42,'AULA 18');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (43,'AULA 19 - CIENCIAS SOCIALES');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (44,'AULA 20');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (45,'AULA 22 - PRIMARIA II');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (46,'AULA 23 - C y T');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (47,'AULA 24 - MATEMÁTICA VI');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (48,'AULA 25');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (49,'AULA 26');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (50,'COORDINACIÓN DE PRÁCTICAS');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (51,'TALLER DE EDUCACIÓN PRIMARIA');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (52,'TÓPICO');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (53,'LABORATORIO DE CÓMPUTO');
INSERT INTO patrimonio_oficinas (id,nombre) VALUES (54,'CENTRO DE CÓMPUTO');
INSERT INTO patrimonio_bienes (id,oficina_id,codigo,denominacion,marca,modelo,color,serie,dimensiones,situacion,estado,observaciones,procedimiento,otros,huella_importacion) VALUES (1,1,'DEMO-PAT-001','Escritorio DEMO','DEMO','MODELO 1','GRIS','SERIE-DEMO-1','ESTÁNDAR','EN USO','BUENO','Registro simulado','DEMO','','demo-1');
INSERT INTO patrimonio_bienes (id,oficina_id,codigo,denominacion,marca,modelo,color,serie,dimensiones,situacion,estado,observaciones,procedimiento,otros,huella_importacion) VALUES (2,1,'DEMO-PAT-002','Silla DEMO','DEMO','MODELO 2','GRIS','SERIE-DEMO-2','ESTÁNDAR','EN USO','BUENO','Registro simulado','DEMO','','demo-2');
INSERT INTO patrimonio_bienes (id,oficina_id,codigo,denominacion,marca,modelo,color,serie,dimensiones,situacion,estado,observaciones,procedimiento,otros,huella_importacion) VALUES (3,1,'DEMO-PAT-003','Computadora DEMO','DEMO','MODELO 3','GRIS','SERIE-DEMO-3','ESTÁNDAR','EN USO','BUENO','Registro simulado','DEMO','','demo-3');
INSERT INTO patrimonio_bienes (id,oficina_id,codigo,denominacion,marca,modelo,color,serie,dimensiones,situacion,estado,observaciones,procedimiento,otros,huella_importacion) VALUES (4,1,'DEMO-PAT-004','Impresora DEMO','DEMO','MODELO 4','GRIS','SERIE-DEMO-4','ESTÁNDAR','EN USO','BUENO','Registro simulado','DEMO','','demo-4');
INSERT INTO patrimonio_bienes (id,oficina_id,codigo,denominacion,marca,modelo,color,serie,dimensiones,situacion,estado,observaciones,procedimiento,otros,huella_importacion) VALUES (5,1,'DEMO-PAT-005','Estante DEMO','DEMO','MODELO 5','GRIS','SERIE-DEMO-5','ESTÁNDAR','EN USO','BUENO','Registro simulado','DEMO','','demo-5');
INSERT INTO patrimonio_bienes (id,oficina_id,codigo,denominacion,marca,modelo,color,serie,dimensiones,situacion,estado,observaciones,procedimiento,otros,huella_importacion) VALUES (6,1,'DEMO-PAT-006','Proyector DEMO','DEMO','MODELO 6','GRIS','SERIE-DEMO-6','ESTÁNDAR','EN USO','BUENO','Registro simulado','DEMO','','demo-6');
INSERT INTO patrimonio_migraciones (clave) VALUES ('oficinas-anexo007');
INSERT INTO clasificadores_orden_compra (orden_id,fila,clasificador,descripcion) VALUES (1,0,'2.3.1.5.1.2','PAPELERIA EN GENERAL, UTILES Y MATERIALES DE OFICINA');
INSERT INTO clasificadores_orden_compra (orden_id,fila,clasificador,descripcion) VALUES (2,0,'2.3.1.5.1.2','PAPELERIA EN GENERAL, UTILES Y MATERIALES DE OFICINA');
INSERT INTO clasificadores_orden_compra (orden_id,fila,clasificador,descripcion) VALUES (3,0,'2.3.1.5.1.2','PAPELERIA EN GENERAL, UTILES Y MATERIALES DE OFICINA');
INSERT INTO clasificadores_orden_compra (orden_id,fila,clasificador,descripcion) VALUES (4,0,'2.3.1.5.1.2','PAPELERIA EN GENERAL, UTILES Y MATERIALES DE OFICINA');
INSERT INTO clasificadores_orden_servicio (orden_id,fila,clasificador,descripcion) VALUES (1,0,'2.3.2.7.11.99','SERVICIOS DIVERSOS');
INSERT INTO clasificadores_orden_servicio (orden_id,fila,clasificador,descripcion) VALUES (2,0,'2.3.2.7.11.99','SERVICIOS DIVERSOS');
INSERT INTO clasificadores_orden_servicio (orden_id,fila,clasificador,descripcion) VALUES (3,0,'2.3.2.7.11.99','SERVICIOS DIVERSOS');
INSERT INTO periodos (id,nombre,activo,cerrado) VALUES (1,'2026',1,NULL);
INSERT INTO caja_chica_gastos (id,periodo_id,indicador,clasificador,situacion,proveedor_id,tipo_comprobante,naturaleza_comprobante,numero_comprobante,fecha_emision,descripcion,op_gravada,igv,importe_total,es_declaracion_jurada,dj_dni,dj_nombres,fecha_registro,dj_personal_id,dj_cargo,dj_oficina) VALUES (1,1,'A','2.3.1.5.1.2','RENDIDO',3,'Factura','ELECTRÓNICO','DEMO-CCF-1','2026-11-10','Útiles de oficina DEMO 1',100,18,118,0,NULL,NULL,'2026-11-10 10:00:00',NULL,'','');
INSERT INTO caja_chica_gastos (id,periodo_id,indicador,clasificador,situacion,proveedor_id,tipo_comprobante,naturaleza_comprobante,numero_comprobante,fecha_emision,descripcion,op_gravada,igv,importe_total,es_declaracion_jurada,dj_dni,dj_nombres,fecha_registro,dj_personal_id,dj_cargo,dj_oficina) VALUES (2,1,'A','2.3.1.5.1.2','RENDIDO',3,'Factura','ELECTRÓNICO','DEMO-CCF-2','2026-11-10','Útiles de oficina DEMO 2',100,18,118,0,NULL,NULL,'2026-11-10 10:00:00',NULL,'','');
INSERT INTO caja_chica_gastos (id,periodo_id,indicador,clasificador,situacion,proveedor_id,tipo_comprobante,naturaleza_comprobante,numero_comprobante,fecha_emision,descripcion,op_gravada,igv,importe_total,es_declaracion_jurada,dj_dni,dj_nombres,fecha_registro,dj_personal_id,dj_cargo,dj_oficina) VALUES (3,2,'A','2.3.1.5.1.2','RENDIDO',3,'Factura','ELECTRÓNICO','DEMO-CCF-3','2026-12-10','Útiles de oficina DEMO 3',150,27,177,0,NULL,NULL,'2026-12-10 10:00:00',NULL,'','');
INSERT INTO caja_chica_gastos (id,periodo_id,indicador,clasificador,situacion,proveedor_id,tipo_comprobante,naturaleza_comprobante,numero_comprobante,fecha_emision,descripcion,op_gravada,igv,importe_total,es_declaracion_jurada,dj_dni,dj_nombres,fecha_registro,dj_personal_id,dj_cargo,dj_oficina) VALUES (4,2,'A','2.3.1.5.1.2','RENDIDO',3,'Factura','ELECTRÓNICO','DEMO-CCF-4','2026-12-10','Útiles de oficina DEMO 4',150,27,177,0,NULL,NULL,'2026-12-10 10:00:00',NULL,'','');
INSERT INTO caja_chica_periodos (id,periodo,monto_apertura,responsable,documento_encargo,fecha_emision,estado,total_gastado,saldo_actual,fecha_cierre,observaciones_cierre,fecha_reapertura,fecha_nuevo_cierre) VALUES (1,'2026-11',1000,'PERSONA DEMO BETA','DEMO-CC-001','2026-11-01','CERRADA',236,764,'2026-11-30','Cierre simulado',NULL,NULL);
INSERT INTO caja_chica_periodos (id,periodo,monto_apertura,responsable,documento_encargo,fecha_emision,estado,total_gastado,saldo_actual,fecha_cierre,observaciones_cierre,fecha_reapertura,fecha_nuevo_cierre) VALUES (2,'2026-12',1500,'PERSONA DEMO BETA','DEMO-CC-002','2026-12-01','ABIERTA',354,1146,NULL,NULL,NULL,NULL);
INSERT INTO caja_chica_reposiciones (id,periodo_id,cheque_rendicion,tipo_pago,numero_operacion,numero_comprobante,fecha_reposicion,monto,observaciones) VALUES (1,2,'DEMO-REND-001','TRANSFERENCIA','DEMO-OP-001','DEMO-REP-001','2026-12-12',100,'Reposición simulada');
INSERT INTO proveedores_caja_chica (id,ruc,senores,direccion,ciudad,telefono) VALUES (1,'20900000000','SUMINISTROS DEMO ALFA S.A.C.','AVENIDA DE PRUEBA 100','CIUDAD DEMO','');
INSERT INTO proveedores_caja_chica (id,ruc,senores,direccion,ciudad,telefono) VALUES (2,'20900000001','SERVICIOS DEMO BETA S.A.C.','AVENIDA DE PRUEBA 101','CIUDAD DEMO','');
INSERT INTO proveedores_caja_chica (id,ruc,senores,direccion,ciudad,telefono) VALUES (3,'20900000002','LIBRERÍA DEMO GAMMA S.A.C.','AVENIDA DE PRUEBA 102','CIUDAD DEMO','');
INSERT INTO proveedores_caja_chica (id,ruc,senores,direccion,ciudad,telefono) VALUES (4,'20900000003','MANTENIMIENTO DEMO DELTA S.A.C.','AVENIDA DE PRUEBA 103','CIUDAD DEMO','');
INSERT INTO proveedores_caja_chica (id,ruc,senores,direccion,ciudad,telefono) VALUES (5,'20900000004','TRANSPORTES DEMO ÉPSILON S.A.C.','AVENIDA DE PRUEBA 104','CIUDAD DEMO','');
INSERT INTO encargos_internos (id,personal_id,responsable,dni,cargo,oficina,actividad,fecha_actividad,recibido_centimos,fecha_apertura,fecha_rendicion,documento,estado) VALUES (1,4,'PERSONA DEMO DELTA','90000004','DOCENTE ESTABLE','FORMACIÓN ACADÉMICA','Actividad simulada DEMO 1','2026-12-03',50000,'2026-12-01','2026-12-11','DEMO-EI-001','ABIERTO');
INSERT INTO encargos_internos (id,personal_id,responsable,dni,cargo,oficina,actividad,fecha_actividad,recibido_centimos,fecha_apertura,fecha_rendicion,documento,estado) VALUES (2,5,'PERSONA DEMO ÉPSILON','90000005','OFICINISTA','ADMINISTRACIÓN','Actividad simulada DEMO 2','2026-12-04',50000,'2026-12-01','2026-12-12','DEMO-EI-002','ABIERTO');
INSERT INTO encargos_internos (id,personal_id,responsable,dni,cargo,oficina,actividad,fecha_actividad,recibido_centimos,fecha_apertura,fecha_rendicion,documento,estado) VALUES (3,6,'PERSONA DEMO ZETA','90000006','AUX. DE BIBLIOTECA','BIBLIOTECA','Actividad simulada DEMO 3','2026-12-05',50000,'2026-12-01','2026-12-13','DEMO-EI-003','CERRADO');
INSERT INTO encargos_internos_gastos (id,encargo_id,tipo_registro,comprobante,naturaleza,numero,fecha,fecha_registro,proveedor_documento,proveedor,descripcion,gravada_centimos,igv_centimos,importe_centimos,observaciones,situacion,tipo_gasto) VALUES (1,1,'COMPROBANTE','Factura','ELECTRÓNICO','DEMO-EIF-1','2026-12-03','2026-12-04','20900000000','SUMINISTROS DEMO ALFA S.A.C.','Materiales para actividad DEMO 1',10000,1800,11800,'','RENDIDO','Materiales');
INSERT INTO encargos_internos_gastos (id,encargo_id,tipo_registro,comprobante,naturaleza,numero,fecha,fecha_registro,proveedor_documento,proveedor,descripcion,gravada_centimos,igv_centimos,importe_centimos,observaciones,situacion,tipo_gasto) VALUES (2,1,'DJ','','','','2026-12-03','2026-12-04','','','Movilidad local DEMO 1',0,0,2000,'Declaración simulada','RENDIDO','Movilidad');
INSERT INTO encargos_internos_gastos (id,encargo_id,tipo_registro,comprobante,naturaleza,numero,fecha,fecha_registro,proveedor_documento,proveedor,descripcion,gravada_centimos,igv_centimos,importe_centimos,observaciones,situacion,tipo_gasto) VALUES (3,2,'COMPROBANTE','Factura','ELECTRÓNICO','DEMO-EIF-2','2026-12-04','2026-12-05','20900000000','SUMINISTROS DEMO ALFA S.A.C.','Materiales para actividad DEMO 2',10000,1800,11800,'','RENDIDO','Materiales');
INSERT INTO encargos_internos_gastos (id,encargo_id,tipo_registro,comprobante,naturaleza,numero,fecha,fecha_registro,proveedor_documento,proveedor,descripcion,gravada_centimos,igv_centimos,importe_centimos,observaciones,situacion,tipo_gasto) VALUES (4,2,'DJ','','','','2026-12-04','2026-12-05','','','Movilidad local DEMO 2',0,0,2000,'Declaración simulada','RENDIDO','Movilidad');
INSERT INTO encargos_internos_gastos (id,encargo_id,tipo_registro,comprobante,naturaleza,numero,fecha,fecha_registro,proveedor_documento,proveedor,descripcion,gravada_centimos,igv_centimos,importe_centimos,observaciones,situacion,tipo_gasto) VALUES (5,3,'COMPROBANTE','Factura','ELECTRÓNICO','DEMO-EIF-3','2026-12-05','2026-12-06','20900000000','SUMINISTROS DEMO ALFA S.A.C.','Materiales para actividad DEMO 3',10000,1800,11800,'','RENDIDO','Materiales');
INSERT INTO encargos_internos_gastos (id,encargo_id,tipo_registro,comprobante,naturaleza,numero,fecha,fecha_registro,proveedor_documento,proveedor,descripcion,gravada_centimos,igv_centimos,importe_centimos,observaciones,situacion,tipo_gasto) VALUES (6,3,'DJ','','','','2026-12-05','2026-12-06','','','Movilidad local DEMO 3',0,0,2000,'Declaración simulada','RENDIDO','Movilidad');
CREATE INDEX idx_patrimonio_oficina ON patrimonio_bienes(oficina_id);
CREATE UNIQUE INDEX un_periodo_activo ON periodos(activo) WHERE activo=1;
CREATE UNIQUE INDEX ordenes_compra_periodo_numero ON ordenes_compra(periodo_id,numero);
CREATE UNIQUE INDEX ordenes_servicio_periodo_numero ON ordenes_servicio(periodo_id,numero);
CREATE UNIQUE INDEX reportes_periodo_numero ON reportes(periodo_id,numero);
CREATE TRIGGER cc_gasto_insertar BEFORE INSERT ON caja_chica_gastos BEGIN
 SELECT CASE WHEN NEW.importe_total<=0 OR NEW.periodo_id IS NULL OR NOT EXISTS(SELECT 1 FROM caja_chica_periodos WHERE id=NEW.periodo_id) THEN RAISE(ABORT,'Gasto o periodo inválido.') END;
 SELECT CASE WHEN NEW.importe_total+COALESCE((SELECT SUM(importe_total) FROM caja_chica_gastos WHERE periodo_id=NEW.periodo_id),0)>(SELECT monto_apertura FROM caja_chica_periodos WHERE id=NEW.periodo_id)+0.000001 THEN RAISE(ABORT,'El gasto supera el saldo disponible.') END;
END;
CREATE TRIGGER cc_gasto_actualizar BEFORE UPDATE ON caja_chica_gastos BEGIN
 SELECT CASE WHEN NEW.periodo_id<>OLD.periodo_id OR NEW.importe_total<=0 THEN RAISE(ABORT,'Gasto o periodo inválido.') END;
 SELECT CASE WHEN NEW.importe_total+COALESCE((SELECT SUM(importe_total) FROM caja_chica_gastos WHERE periodo_id=NEW.periodo_id AND id<>OLD.id),0)>(SELECT monto_apertura FROM caja_chica_periodos WHERE id=NEW.periodo_id)+0.000001 THEN RAISE(ABORT,'El gasto supera el saldo disponible.') END;
END;
CREATE TRIGGER cc_apertura_actualizar BEFORE UPDATE OF monto_apertura ON caja_chica_periodos BEGIN
 SELECT CASE WHEN NEW.monto_apertura<=0 OR NEW.monto_apertura<COALESCE((SELECT SUM(importe_total) FROM caja_chica_gastos WHERE periodo_id=OLD.id),0) THEN RAISE(ABORT,'El fondo debe ser positivo y cubrir los gastos registrados.') END;
END;
CREATE INDEX idx_encargos_gastos_encargo ON encargos_internos_gastos(encargo_id);
CREATE INDEX idx_encargos_actividad ON encargos_internos(actividad,fecha_actividad);
CREATE TRIGGER ei_gasto_eliminar BEFORE DELETE ON encargos_internos_gastos BEGIN
 SELECT CASE WHEN (SELECT estado FROM encargos_internos WHERE id=OLD.encargo_id)<>'ABIERTO' THEN RAISE(ABORT,'El encargo está cerrado.') END;
END;
CREATE TRIGGER personal_dni_insert BEFORE INSERT ON personal WHEN NEW.dni IS NULL OR LENGTH(NEW.dni)<>8 OR NEW.dni GLOB '*[^0-9]*' BEGIN SELECT RAISE(ABORT,'DNI debe tener 8 digitos'); END;
CREATE TRIGGER personal_dni_update BEFORE UPDATE OF dni ON personal WHEN NEW.dni IS NULL OR LENGTH(NEW.dni)<>8 OR NEW.dni GLOB '*[^0-9]*' BEGIN SELECT RAISE(ABORT,'DNI debe tener 8 digitos'); END;
CREATE TRIGGER ei_gasto_insertar BEFORE INSERT ON encargos_internos_gastos BEGIN
 SELECT CASE WHEN COALESCE((SELECT estado FROM encargos_internos WHERE id=NEW.encargo_id),'')<>'ABIERTO' THEN RAISE(ABORT,'El encargo no está abierto.') END;
 SELECT CASE WHEN NEW.importe_centimos+COALESCE((SELECT SUM(importe_centimos) FROM encargos_internos_gastos WHERE encargo_id=NEW.encargo_id),0)>(SELECT recibido_centimos FROM encargos_internos WHERE id=NEW.encargo_id) THEN RAISE(ABORT,'El gasto supera el saldo del encargo.') END;
END;
CREATE TRIGGER ei_gasto_actualizar BEFORE UPDATE ON encargos_internos_gastos BEGIN
 SELECT CASE WHEN NEW.encargo_id<>OLD.encargo_id THEN RAISE(ABORT,'No se permite trasladar gastos entre encargos.') END;
 SELECT CASE WHEN (SELECT estado FROM encargos_internos WHERE id=OLD.encargo_id)<>'ABIERTO' THEN RAISE(ABORT,'El encargo está cerrado.') END;
 SELECT CASE WHEN NEW.importe_centimos+COALESCE((SELECT SUM(importe_centimos) FROM encargos_internos_gastos WHERE encargo_id=NEW.encargo_id AND id<>OLD.id),0)>(SELECT recibido_centimos FROM encargos_internos WHERE id=NEW.encargo_id) THEN RAISE(ABORT,'El gasto supera el saldo del encargo.') END;
END;
CREATE TRIGGER ei_monto_actualizar BEFORE UPDATE OF recibido_centimos ON encargos_internos BEGIN
 SELECT CASE WHEN NEW.recibido_centimos<COALESCE((SELECT SUM(importe_centimos) FROM encargos_internos_gastos WHERE encargo_id=OLD.id),0) THEN RAISE(ABORT,'El monto recibido no puede ser menor que el gasto registrado.') END;
END;
COMMIT;
PRAGMA foreign_keys=ON;
