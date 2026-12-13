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
