CREATE TABLE IF NOT EXISTS caja_chica_gastos (id INTEGER PRIMARY KEY AUTOINCREMENT, periodo_id INTEGER, indicador TEXT NOT NULL, clasificador TEXT, situacion TEXT, proveedor_id INTEGER, tipo_comprobante TEXT, naturaleza_comprobante TEXT, numero_comprobante TEXT, fecha_emision TEXT, descripcion TEXT, op_gravada REAL DEFAULT 0, igv REAL DEFAULT 0, importe_total REAL NOT NULL, es_declaracion_jurada INTEGER DEFAULT 0, dj_dni TEXT, dj_nombres TEXT, fecha_registro TEXT, FOREIGN KEY(periodo_id) REFERENCES caja_chica_periodos(id), FOREIGN KEY(proveedor_id) REFERENCES proveedores_caja_chica(id));
-- @statement
CREATE TABLE IF NOT EXISTS caja_chica_indicadores (id INTEGER PRIMARY KEY AUTOINCREMENT, codigo TEXT UNIQUE, descripcion TEXT);
-- @statement
CREATE TABLE IF NOT EXISTS caja_chica_periodos (id INTEGER PRIMARY KEY AUTOINCREMENT, periodo TEXT UNIQUE NOT NULL, monto_apertura REAL NOT NULL, responsable TEXT NOT NULL, documento_encargo TEXT NOT NULL, fecha_emision TEXT NOT NULL, estado TEXT NOT NULL, total_gastado REAL DEFAULT 0, saldo_actual REAL DEFAULT 0, fecha_cierre TEXT, observaciones_cierre TEXT, fecha_reapertura TEXT, fecha_nuevo_cierre TEXT);
-- @statement
CREATE TABLE IF NOT EXISTS caja_chica_reposiciones ( id INTEGER PRIMARY KEY AUTOINCREMENT, periodo_id INTEGER NOT NULL, cheque_rendicion TEXT, tipo_pago TEXT NOT NULL, numero_operacion TEXT, numero_comprobante TEXT, fecha_reposicion TEXT NOT NULL, monto REAL NOT NULL, observaciones TEXT, FOREIGN KEY(periodo_id) REFERENCES caja_chica_periodos(id));
-- @statement
CREATE TABLE IF NOT EXISTS proveedores_caja_chica (id INTEGER PRIMARY KEY AUTOINCREMENT, ruc TEXT UNIQUE NOT NULL, senores TEXT NOT NULL, direccion TEXT, ciudad TEXT, telefono TEXT);
-- @statement
CREATE TRIGGER IF NOT EXISTS cc_gasto_insertar BEFORE INSERT ON caja_chica_gastos BEGIN
 SELECT CASE WHEN NEW.importe_total<=0 OR NEW.periodo_id IS NULL OR NOT EXISTS(SELECT 1 FROM caja_chica_periodos WHERE id=NEW.periodo_id) THEN RAISE(ABORT,'Gasto o periodo inválido.') END;
 SELECT CASE WHEN NEW.importe_total+COALESCE((SELECT SUM(importe_total) FROM caja_chica_gastos WHERE periodo_id=NEW.periodo_id),0)>(SELECT monto_apertura FROM caja_chica_periodos WHERE id=NEW.periodo_id)+0.000001 THEN RAISE(ABORT,'El gasto supera el saldo disponible.') END;
END;
-- @statement
CREATE TRIGGER IF NOT EXISTS cc_gasto_actualizar BEFORE UPDATE ON caja_chica_gastos BEGIN
 SELECT CASE WHEN NEW.periodo_id<>OLD.periodo_id OR NEW.importe_total<=0 THEN RAISE(ABORT,'Gasto o periodo inválido.') END;
 SELECT CASE WHEN NEW.importe_total+COALESCE((SELECT SUM(importe_total) FROM caja_chica_gastos WHERE periodo_id=NEW.periodo_id AND id<>OLD.id),0)>(SELECT monto_apertura FROM caja_chica_periodos WHERE id=NEW.periodo_id)+0.000001 THEN RAISE(ABORT,'El gasto supera el saldo disponible.') END;
END;
-- @statement
CREATE TRIGGER IF NOT EXISTS cc_apertura_actualizar BEFORE UPDATE OF monto_apertura ON caja_chica_periodos BEGIN
 SELECT CASE WHEN NEW.monto_apertura<=0 OR NEW.monto_apertura<COALESCE((SELECT SUM(importe_total) FROM caja_chica_gastos WHERE periodo_id=OLD.id),0) THEN RAISE(ABORT,'El fondo debe ser positivo y cubrir los gastos registrados.') END;
END;
