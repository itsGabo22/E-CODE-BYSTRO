INSERT INTO usuarios (
    rol, nombre, email, password_hash, turno, puntos_loyalty, es_invitado,
    estacion_cocina, zona_atencion, caja_asignada, nivel_acceso
) VALUES
('COMENSAL', 'Comensal Demo', 'comensal.demo@ecodebystro.com',
 '$2a$10$nkfeZg3LhzPUp.qz.F6UcusN6FxkBoINiVZmVsSuDjcO7BWvpPOUy',
 NULL, 0, FALSE, NULL, NULL, NULL, 1),
('COCINERO', 'Cocinero Demo', 'cocinero.demo@ecodebystro.com',
 '$2a$10$nkfeZg3LhzPUp.qz.F6UcusN6FxkBoINiVZmVsSuDjcO7BWvpPOUy',
 'MANANA', 0, TRUE, 'CALIENTE', NULL, NULL, 1),
('MESERO', 'Mesero Demo', 'mesero.demo@ecodebystro.com',
 '$2a$10$nkfeZg3LhzPUp.qz.F6UcusN6FxkBoINiVZmVsSuDjcO7BWvpPOUy',
 'TARDE', 0, TRUE, NULL, 'ZONA_A', NULL, 1),
('CAJERO', 'Cajero Demo', 'cajero.demo@ecodebystro.com',
 '$2a$10$nkfeZg3LhzPUp.qz.F6UcusN6FxkBoINiVZmVsSuDjcO7BWvpPOUy',
 'TARDE', 0, TRUE, NULL, NULL, 1, 1),
('ADMIN', 'Admin Demo', 'admin.demo@ecodebystro.com',
 '$2a$10$nkfeZg3LhzPUp.qz.F6UcusN6FxkBoINiVZmVsSuDjcO7BWvpPOUy',
 NULL, 0, TRUE, NULL, NULL, NULL, 1);
