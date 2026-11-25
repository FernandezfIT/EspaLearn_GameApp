-- Contabilidad interna diaria de F3; no representa el saldo de la organización Groq.
CREATE TABLE presupuesto_groq (
    dia_utc DATE PRIMARY KEY,
    intentos INT NOT NULL DEFAULT 0,
    tokens BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_presupuesto_no_negativo CHECK (intentos >= 0 AND tokens >= 0)
) ENGINE=InnoDB;
