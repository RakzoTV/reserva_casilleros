-- Indices unicos parciales (JPA no los genera). Se ejecuta despues de que Hibernate crea las tablas.

-- RN-01: un casillero y un estudiante tienen como maximo un alquiler vigente
CREATE UNIQUE INDEX IF NOT EXISTS ux_alquiler_casillero ON alquiler (id_casillero)
  WHERE estado IN ('RESERVADO', 'ACTIVO');
CREATE UNIQUE INDEX IF NOT EXISTS ux_alquiler_estudiante ON alquiler (id_estudiante)
  WHERE estado IN ('RESERVADO', 'ACTIVO');

-- Un estudiante bloquea un solo casillero a la vez
CREATE UNIQUE INDEX IF NOT EXISTS ux_casillero_bloqueado_por ON casillero (bloqueado_por)
  WHERE estado = 'BLOQUEADO';

-- Un solo pago fisico pendiente por alquiler
CREATE UNIQUE INDEX IF NOT EXISTS ux_pago_pendiente ON pago (id_alquiler)
  WHERE estado = 'PENDIENTE';

-- Dos casilleros no pueden ocupar el mismo lugar de un estante
CREATE UNIQUE INDEX IF NOT EXISTS ux_casillero_posicion ON casillero (id_estante, fila, columna);

-- Hibernate no actualiza los valores permitidos de una tabla que ya existe: aqui se agrega INHABILITADO
ALTER TABLE casillero DROP CONSTRAINT IF EXISTS casillero_estado_check;
ALTER TABLE casillero ADD CONSTRAINT casillero_estado_check
  CHECK (estado IN ('LIBRE', 'BLOQUEADO', 'RESERVADO', 'OCUPADO', 'INHABILITADO'));
