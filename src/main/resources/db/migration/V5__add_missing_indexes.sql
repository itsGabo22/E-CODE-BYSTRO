-- Índice compuesto para consultas del panel de mesero.
-- Soporta la query: findAllByAtendidaFalseOrderByFechaSolicitudAsc()
-- que se ejecuta frecuentemente en el Staff Hub Panel.
CREATE INDEX idx_notificaciones_atendida
    ON notificaciones_mesa (atendida, fecha_solicitud);

-- Índice de apoyo para historial de pedidos por comensal.
-- Soporta: findByComensalIdAndEstado(comensalId, DELIVERED)
CREATE INDEX idx_pedidos_comensal_estado
    ON pedidos (comensal_id, estado);
