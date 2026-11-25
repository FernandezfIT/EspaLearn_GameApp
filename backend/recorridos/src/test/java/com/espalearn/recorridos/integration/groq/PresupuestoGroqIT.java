package com.espalearn.recorridos.integration.groq;

import com.espalearn.recorridos.RecorridosApplication;
import com.espalearn.recorridos.integration.groq.PresupuestoGroq.Limites;
import java.time.LocalDate;
import java.util.Objects;
import java.util.ArrayList;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import static org.junit.jupiter.api.Assertions.*;

/** Las reservas son SQL reales; no se configura ningún proveedor. */
@SpringBootTest(classes = RecorridosApplication.class, webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("demo")
class PresupuestoGroqIT {
    private static final Limites DEMO = new Limites(12, 4096, 512);
    private static final LocalDate BASE = LocalDate.of(2099, 12, 20);
    @Autowired PresupuestoGroq presupuesto;
    @Autowired JdbcTemplate sql;

    @DynamicPropertySource static void base(DynamicPropertyRegistry p) {
        String url = System.getenv().getOrDefault("F1_TEST_DB_URL", "jdbc:mysql://127.0.0.1:3308/espalearn_test?connectionTimeZone=UTC");
        if (!url.contains("/espalearn_test?")) throw new IllegalStateException("La integración exige espalearn_test.");
        p.add("spring.datasource.url", () -> url);
        p.add("spring.datasource.password", () -> Objects.requireNonNull(System.getenv("MYSQL_PASSWORD")));
        p.add("espalearn.groq.enabled", () -> false);
    }

    @Test void admiteSoloOchoReservasDe512SiElUsoEsDesconocidoAunqueLleguenJuntas() throws Exception {
        sql.update("DELETE FROM presupuesto_groq WHERE dia_utc = ?", BASE);
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var resultados = new ArrayList<Future<Boolean>>();
            for (int i = 0; i < 16; i++) {
                resultados.add(pool.submit(() -> presupuesto.reservar(BASE, DEMO).isPresent()));
            }
            int aceptadas = 0;
            for (var resultado : resultados) { if (resultado.get(10, TimeUnit.SECONDS)) { aceptadas++; } }
            assertEquals(8, aceptadas);
        }
        assertEquals(8, intentos(BASE));
        assertEquals(4096L, tokens(BASE));
    }

    @Test void reconciliacionLiberaMargenPeroNoDevuelveLaSolicitud() {
        var dia = BASE.plusDays(1);
        sql.update("DELETE FROM presupuesto_groq WHERE dia_utc = ?", dia);
        for (int i = 0; i < 12; i++) {
            presupuesto.reconciliar(presupuesto.reservar(dia, DEMO).orElseThrow(), 254);
        }
        assertTrue(presupuesto.reservar(dia, DEMO).isEmpty());
        assertEquals(12, intentos(dia));
        assertEquals(3048L, tokens(dia));
    }

    @Test void usoMayorAlEstimadoSeCuentaCompletoYElDiaSiguienteTieneSuPropioCupo() {
        var dia = BASE.plusDays(2);
        var siguiente = dia.plusDays(1);
        sql.update("DELETE FROM presupuesto_groq WHERE dia_utc IN (?, ?)", dia, siguiente);
        var anterior = presupuesto.reservar(dia, DEMO).orElseThrow();
        presupuesto.reservar(siguiente, DEMO).orElseThrow();
        presupuesto.reconciliar(anterior, 4200);
        assertEquals(4200L, tokens(dia));
        assertTrue(presupuesto.reservar(dia, DEMO).isEmpty());
        assertEquals(512L, tokens(siguiente));
        assertTrue(presupuesto.reservar(siguiente, DEMO).isPresent());
    }

    private int intentos(LocalDate dia) {
        return sql.queryForObject("SELECT intentos FROM presupuesto_groq WHERE dia_utc = ?", Integer.class, dia);
    }

    private long tokens(LocalDate dia) {
        return sql.queryForObject("SELECT tokens FROM presupuesto_groq WHERE dia_utc = ?", Long.class, dia);
    }
}
