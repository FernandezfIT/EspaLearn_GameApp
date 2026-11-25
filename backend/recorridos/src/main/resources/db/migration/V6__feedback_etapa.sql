-- Una reserva por cierre y versión. El texto inicial es la alternativa editorial.
CREATE TABLE feedback_etapa (
    cierre_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    version_prompt VARCHAR(40) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    estado VARCHAR(16) NOT NULL,
    texto VARCHAR(500) NOT NULL,
    modelo VARCHAR(100),
    creado_ms BIGINT NOT NULL,
    vence_ms BIGINT,
    PRIMARY KEY (cierre_id, version_prompt),
    CONSTRAINT fk_feedback_cierre FOREIGN KEY (cierre_id) REFERENCES cierres_etapa(id),
    CONSTRAINT ck_feedback_estado CHECK (
        (estado = 'GENERANDO' AND vence_ms IS NOT NULL AND modelo IS NULL) OR
        (estado = 'GROQ' AND vence_ms IS NULL AND modelo IS NOT NULL) OR
        (estado = 'LOCAL' AND vence_ms IS NULL AND modelo IS NULL)
    )
) ENGINE=InnoDB;
