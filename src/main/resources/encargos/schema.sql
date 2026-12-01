-- Migración aditiva: no modifica ninguna tabla, trigger ni dato de Caja Chica.
CREATE TABLE IF NOT EXISTS encargos_internos (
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
-- @statement
CREATE TABLE IF NOT EXISTS encargos_internos_gastos (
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
 observaciones TEXT NOT NULL DEFAULT '', situacion TEXT NOT NULL DEFAULT 'RENDIDO',
 CHECK((tipo_registro='DJ' AND comprobante='' AND naturaleza='' AND numero='' AND proveedor='' AND proveedor_documento='' AND gravada_centimos=0 AND igv_centimos=0)
 OR (tipo_registro='COMPROBANTE' AND comprobante IN ('Factura','Boleta de Venta','Recibo por Honorarios','Ticket autorizado') AND naturaleza IN ('FÍSICO','ELECTRÓNICO')
 AND length(trim(numero))>0 AND length(trim(proveedor))>0 AND observaciones='' AND gravada_centimos+igv_centimos=importe_centimos))
);
-- @statement
CREATE INDEX IF NOT EXISTS idx_encargos_gastos_encargo ON encargos_internos_gastos(encargo_id);
-- @statement
CREATE INDEX IF NOT EXISTS idx_encargos_actividad ON encargos_internos(actividad,fecha_actividad);
-- @statement
-- Reemplaza el trigger antiguo también en bases ya utilizadas.
DROP TRIGGER IF EXISTS ei_gasto_insertar;
-- @statement
CREATE TRIGGER IF NOT EXISTS ei_gasto_insertar BEFORE INSERT ON encargos_internos_gastos BEGIN
 SELECT CASE WHEN COALESCE((SELECT estado FROM encargos_internos WHERE id=NEW.encargo_id),'')<>'ABIERTO' THEN RAISE(ABORT,'El encargo no está abierto.') END;
 SELECT CASE WHEN NEW.importe_centimos+COALESCE((SELECT SUM(importe_centimos) FROM encargos_internos_gastos WHERE encargo_id=NEW.encargo_id),0)>(SELECT recibido_centimos FROM encargos_internos WHERE id=NEW.encargo_id) THEN RAISE(ABORT,'El gasto supera el saldo del encargo.') END;
END;
-- @statement
-- Reemplaza el trigger antiguo también en bases ya utilizadas.
DROP TRIGGER IF EXISTS ei_gasto_actualizar;
-- @statement
CREATE TRIGGER IF NOT EXISTS ei_gasto_actualizar BEFORE UPDATE ON encargos_internos_gastos BEGIN
 SELECT CASE WHEN NEW.encargo_id<>OLD.encargo_id THEN RAISE(ABORT,'No se permite trasladar gastos entre encargos.') END;
 SELECT CASE WHEN (SELECT estado FROM encargos_internos WHERE id=OLD.encargo_id)<>'ABIERTO' THEN RAISE(ABORT,'El encargo está cerrado.') END;
 SELECT CASE WHEN NEW.importe_centimos+COALESCE((SELECT SUM(importe_centimos) FROM encargos_internos_gastos WHERE encargo_id=NEW.encargo_id AND id<>OLD.id),0)>(SELECT recibido_centimos FROM encargos_internos WHERE id=NEW.encargo_id) THEN RAISE(ABORT,'El gasto supera el saldo del encargo.') END;
END;
-- @statement
CREATE TRIGGER IF NOT EXISTS ei_gasto_eliminar BEFORE DELETE ON encargos_internos_gastos BEGIN
 SELECT CASE WHEN (SELECT estado FROM encargos_internos WHERE id=OLD.encargo_id)<>'ABIERTO' THEN RAISE(ABORT,'El encargo está cerrado.') END;
END;
-- @statement
-- Reemplaza el trigger antiguo también en bases ya utilizadas.
DROP TRIGGER IF EXISTS ei_monto_actualizar;
-- @statement
CREATE TRIGGER IF NOT EXISTS ei_monto_actualizar BEFORE UPDATE OF recibido_centimos ON encargos_internos BEGIN
 SELECT CASE WHEN NEW.recibido_centimos<COALESCE((SELECT SUM(importe_centimos) FROM encargos_internos_gastos WHERE encargo_id=OLD.id),0) THEN RAISE(ABORT,'El monto recibido no puede ser menor que el gasto registrado.') END;
END;
