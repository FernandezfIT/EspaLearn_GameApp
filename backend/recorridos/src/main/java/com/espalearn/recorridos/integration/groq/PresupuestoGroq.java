package com.espalearn.recorridos.integration.groq;

import java.time.LocalDate;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Contabilidad previa a una llamada; no mantiene la transacción abierta durante el HTTP. */
@Service
public class PresupuestoGroq {
    private final JdbcTemplate sql;

    public PresupuestoGroq(JdbcTemplate sql) { this.sql = sql; }

    public record Limites(int intentosDia, int tokensDia, int reservaTokens) {
        public Limites {
            if (intentosDia <= 0 || reservaTokens <= 0 || tokensDia < reservaTokens) {
                throw new IllegalArgumentException("Presupuesto Groq inválido");
            }
        }
    }

    record Reserva(LocalDate diaUtc, int estimados) { }

    @Transactional(timeout = 5)
    public Optional<Reserva> reservar(LocalDate diaUtc, Limites limites) {
        sql.update("""
                INSERT INTO presupuesto_groq (dia_utc) VALUES (?) ON DUPLICATE KEY UPDATE dia_utc = dia_utc
                """, diaUtc);
        int filas = sql.update("""
                UPDATE presupuesto_groq SET intentos = intentos + 1, tokens = tokens + ?
                WHERE dia_utc = ? AND intentos < ? AND tokens + ? <= ?
                """, limites.reservaTokens(), diaUtc, limites.intentosDia(), limites.reservaTokens(), limites.tokensDia());
        return filas == 1 ? Optional.of(new Reserva(diaUtc, limites.reservaTokens())) : Optional.empty();
    }

    /** Ajustar una vez con el uso informado; atribuirlo al día original incluso después de medianoche. */
    @Transactional(timeout = 5)
    public void reconciliar(Reserva reserva, int tokensReales) {
        if (tokensReales < 0) { throw new IllegalArgumentException("Uso negativo"); }
        if (tokensReales == reserva.estimados()) { return; }
        int filas = sql.update("""
                UPDATE presupuesto_groq SET tokens = tokens + ? WHERE dia_utc = ?
                """, (long) tokensReales - reserva.estimados(), reserva.diaUtc());
        if (filas != 1) {
            throw new IllegalStateException("No se encontró el día reservado para Groq");
        }
    }
}
