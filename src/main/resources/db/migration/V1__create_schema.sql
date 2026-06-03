CREATE TABLE usuarios (
    id BIGSERIAL PRIMARY KEY,
    rol VARCHAR(30) NOT NULL,
    nombre VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    turno VARCHAR(80),
    puntos_loyalty INTEGER NOT NULL DEFAULT 0,
    es_invitado BOOLEAN NOT NULL DEFAULT TRUE,
    estacion_cocina VARCHAR(80),
    zona_atencion VARCHAR(80),
    caja_asignada INTEGER,
    nivel_acceso INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE categorias (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    descripcion TEXT,
    activa BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE productos (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    descripcion TEXT,
    precio NUMERIC(12, 2) NOT NULL,
    agotado BOOLEAN NOT NULL DEFAULT FALSE,
    categoria_id BIGINT NOT NULL,
    imagen_url VARCHAR(500),
    CONSTRAINT fk_productos_categoria FOREIGN KEY (categoria_id) REFERENCES categorias (id)
);

CREATE TABLE pedidos (
    id BIGSERIAL PRIMARY KEY,
    id_mesa VARCHAR(40) NOT NULL,
    comensal_id BIGINT NOT NULL,
    fecha_creacion TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    total NUMERIC(12, 2) NOT NULL,
    es_temporal BOOLEAN NOT NULL DEFAULT TRUE,
    estado VARCHAR(40) NOT NULL,
    CONSTRAINT fk_pedidos_comensal FOREIGN KEY (comensal_id) REFERENCES usuarios (id)
);

CREATE TABLE detalles_pedido (
    id BIGSERIAL PRIMARY KEY,
    pedido_id BIGINT NOT NULL,
    producto_id BIGINT NOT NULL,
    cantidad INTEGER NOT NULL,
    instrucciones_especiales TEXT,
    subtotal NUMERIC(12, 2) NOT NULL,
    CONSTRAINT fk_detalles_pedido FOREIGN KEY (pedido_id) REFERENCES pedidos (id),
    CONSTRAINT fk_detalles_producto FOREIGN KEY (producto_id) REFERENCES productos (id)
);

CREATE TABLE pagos (
    id BIGSERIAL PRIMARY KEY,
    pedido_id BIGINT NOT NULL,
    cajero_id BIGINT,
    monto NUMERIC(12, 2) NOT NULL,
    fecha_transaccion TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    exitoso BOOLEAN NOT NULL DEFAULT FALSE,
    metodo VARCHAR(40) NOT NULL,
    transaccion_externa_id VARCHAR(160),
    CONSTRAINT fk_pagos_pedido FOREIGN KEY (pedido_id) REFERENCES pedidos (id),
    CONSTRAINT fk_pagos_cajero FOREIGN KEY (cajero_id) REFERENCES usuarios (id)
);

CREATE TABLE notificaciones_mesa (
    id BIGSERIAL PRIMARY KEY,
    id_mesa VARCHAR(40) NOT NULL,
    tipo_solicitud VARCHAR(40) NOT NULL,
    fecha_solicitud TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    atendida BOOLEAN NOT NULL DEFAULT FALSE,
    requires_limpieza BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE UNIQUE INDEX uk_usuarios_email ON usuarios (email);
CREATE INDEX idx_pedidos_estado ON pedidos (estado);
CREATE INDEX idx_pedidos_id_mesa ON pedidos (id_mesa);
CREATE INDEX idx_productos_agotado ON productos (agotado);
