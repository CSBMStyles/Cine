-- Índices de login y listados. Se separan del baseline para poder
-- baselinar una base existente en V1 y aplicar V2 sin recrear tablas.

-- Índices de login y listados (tarea 8.0 / 4.8)
ALTER TABLE cliente ADD CONSTRAINT uk_cliente_correo UNIQUE (correo);
ALTER TABLE administrador ADD CONSTRAINT uk_administrador_correo UNIQUE (correo);
ALTER TABLE administrador_teatro ADD CONSTRAINT uk_administrador_teatro_correo UNIQUE (correo);
ALTER TABLE sesion_refresh ADD INDEX idx_sesion_refresh_cedula (cedula);
ALTER TABLE horario ADD INDEX idx_horario_fecha_inicio (fecha_inicio);
ALTER TABLE compra ADD INDEX idx_compra_fecha_compra (fecha_compra);
ALTER TABLE compra ADD INDEX idx_compra_cliente_fecha (cliente_cedula, fecha_compra);
ALTER TABLE cupon ADD INDEX idx_cupon_fecha_vencimiento (fecha_vencimiento);
ALTER TABLE pelicula ADD CONSTRAINT uk_pelicula_nombre UNIQUE (nombre);
ALTER TABLE sala ADD CONSTRAINT uk_sala_teatro_nombre UNIQUE (teatro_id, nombre);
ALTER TABLE teatro ADD CONSTRAINT uk_teatro_ciudad_direccion UNIQUE (ciudad_id, direccion);
ALTER TABLE pelicula_disposicion ADD INDEX idx_pd_ciudad_estado_pelicula (ciudad_id, estado_pelicula, pelicula_id);
ALTER TABLE confiteria ADD INDEX idx_confiteria_categoria (categoria);
ALTER TABLE comentario ADD INDEX idx_comentario_pelicula_fecha (pelicula_id, fecha);
ALTER TABLE cupon_cliente ADD INDEX idx_cupon_cliente_cliente_estado (cliente_cedula, estado);
