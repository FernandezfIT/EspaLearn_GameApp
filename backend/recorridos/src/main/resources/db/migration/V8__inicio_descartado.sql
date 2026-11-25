-- Retener las claves de solicitudes ya usadas aunque su recorrido se borre.
-- Una referencia nula identifica un inicio invalidado por descarte; no se puede volver a ejecutar.
ALTER TABLE solicitudes_inicio DROP FOREIGN KEY fk_solicitud_recorrido;
ALTER TABLE solicitudes_inicio
    MODIFY recorrido_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NULL;
ALTER TABLE solicitudes_inicio ADD CONSTRAINT fk_solicitud_recorrido
    FOREIGN KEY (recorrido_id) REFERENCES recorridos(id) ON DELETE SET NULL;
