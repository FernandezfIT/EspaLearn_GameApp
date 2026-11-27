-- Orden normal persistido para que los nodos no cambien si cambia el reloj del servidor.
-- Los repasos no ocupan posiciones. No se modifican palabras, etapas, UUID, perfil ni feedback.
ALTER TABLE recorridos ADD orden_mapa INT NULL;

UPDATE recorridos r
JOIN (
    SELECT id, ROW_NUMBER() OVER (PARTITION BY aprendiz_id ORDER BY creado_en, id) AS posicion
    FROM recorridos WHERE tipo = 'NORMAL'
) historia ON historia.id = r.id
SET r.orden_mapa = historia.posicion;

ALTER TABLE recorridos
    ADD CONSTRAINT uq_orden_mapa UNIQUE (aprendiz_id, orden_mapa),
    ADD CONSTRAINT ck_orden_mapa CHECK (orden_mapa IS NULL OR (tipo = 'NORMAL' AND orden_mapa > 0));
-- NULL se admite por compatibilidad con ejecutables anteriores. El mapa rechaza un NORMAL sin orden.
-- Nuevos inicios asignan MAX(orden_mapa)+1 bajo el mismo bloqueo por aprendiz de F4.
