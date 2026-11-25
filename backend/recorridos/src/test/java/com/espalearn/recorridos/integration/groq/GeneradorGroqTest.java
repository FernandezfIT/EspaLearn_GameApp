package com.espalearn.recorridos.integration.groq;

import com.espalearn.recorridos.integration.groq.ClienteGroq.*;
import com.espalearn.recorridos.integration.groq.PresupuestoGroq.*;
import com.espalearn.recorridos.service.GeneradorFeedback.Borrador;
import com.espalearn.recorridos.service.SelectorContextoFeedback.Contexto;
import java.time.*;
import java.util.Optional;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GeneradorGroqTest {
    private static final Contexto CONTEXTO = new Contexto("Pera", null, "La pera puede ser verde o amarilla.");
    private static final Limites LIMITES = new Limites(12, 4096, 512);
    private static final LocalDate DIA = LocalDate.parse("2026-11-25");
    private static final Reserva RESERVA = new Reserva(DIA, 512);
    private static final Frase FRASE = new Frase("¡Recuerda que la pera puede ser amarilla!",
            Optional.of(new Uso(166, 88, 254, 55)));
    private final PresupuestoGroq presupuesto = mock(PresupuestoGroq.class);
    private final Clock reloj = mock(Clock.class);

    @Test void reservaAntesDeLlamarYReconciliaAlDiaOriginal() {
        var inicio = Instant.parse("2026-11-25T23:59:59Z");
        when(reloj.instant()).thenReturn(inicio, inicio.plusSeconds(2));
        when(presupuesto.reservar(DIA, LIMITES)).thenReturn(Optional.of(RESERVA));
        var resultado = generador(contexto -> {
            verify(presupuesto).reservar(DIA, LIMITES);
            return FRASE;
        }).generar(CONTEXTO);
        assertEquals(Optional.of(new Borrador(FRASE.texto(), "modelo-demo")), resultado);
        verify(presupuesto).reconciliar(RESERVA, 254);
    }

    @Test void agotamientoInternoNoEnviaHttp() {
        ahoraFijo();
        when(presupuesto.reservar(DIA, LIMITES)).thenReturn(Optional.empty());
        assertTrue(generador(c -> fail("No debe consultar al proveedor")).generar(CONTEXTO).isEmpty());
        verify(presupuesto, never()).reconciliar(any(), anyInt());
    }

    @Test void ausenciaDeMetricasConservaTodaLaReserva() {
        ahoraFijo();
        when(presupuesto.reservar(DIA, LIMITES)).thenReturn(Optional.of(RESERVA));
        var resultado = generador(c -> new Fallo(Motivo.TIMEOUT, null, Optional.empty(), Optional.empty()))
                .generar(CONTEXTO);
        assertTrue(resultado.isEmpty());
        verify(presupuesto).reservar(DIA, LIMITES);
        verify(presupuesto, never()).reconciliar(any(), anyInt());
    }

    @Test void fraseInvalidaConMetricasTambienCuenta() {
        ahoraFijo();
        when(presupuesto.reservar(DIA, LIMITES)).thenReturn(Optional.of(RESERVA));
        var resultado = generador(c -> new Fallo(Motivo.RESPUESTA_INVALIDA, 200, Optional.empty(), FRASE.uso()))
                .generar(CONTEXTO);
        assertTrue(resultado.isEmpty());
        verify(presupuesto).reconciliar(RESERVA, 254);
    }

    @Test void cuotaPausaSolicitudesNuevasSinReintentar() {
        var inicio = Instant.parse("2026-11-25T12:00:00Z");
        when(reloj.instant()).thenReturn(inicio, inicio, inicio.plusSeconds(11), inicio.plusSeconds(12));
        when(presupuesto.reservar(DIA, LIMITES)).thenReturn(Optional.of(RESERVA));
        var llamadas = new AtomicInteger();
        var generador = generador(c -> llamadas.getAndIncrement() == 0
                ? new Fallo(Motivo.CUOTA, 429, Optional.of("12"), Optional.empty()) : FRASE);
        assertTrue(generador.generar(CONTEXTO).isEmpty());
        assertTrue(generador.generar(CONTEXTO).isEmpty());
        assertEquals(1, llamadas.get());
        verify(presupuesto).reservar(DIA, LIMITES);
        assertTrue(generador.generar(CONTEXTO).isPresent());
        assertEquals(2, llamadas.get());
    }

    @Test void solicitudConcurrenteNoEsperaNiGastaOtroCupo() throws Exception {
        ahoraFijo();
        when(presupuesto.reservar(DIA, LIMITES)).thenReturn(Optional.of(RESERVA));
        var entro = new CountDownLatch(1);
        var liberar = new CountDownLatch(1);
        var generador = generador(c -> {
            entro.countDown();
            try { assertTrue(liberar.await(5, TimeUnit.SECONDS)); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new AssertionError(e); }
            return FRASE;
        });
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var primera = pool.submit(() -> generador.generar(CONTEXTO));
            try {
                assertTrue(entro.await(5, TimeUnit.SECONDS));
                assertTrue(generador.generar(CONTEXTO).isEmpty());
                verify(presupuesto).reservar(DIA, LIMITES);
            } finally { liberar.countDown(); }
            assertTrue(primera.get(5, TimeUnit.SECONDS).isPresent());
        }
    }

    private void ahoraFijo() { when(reloj.instant()).thenReturn(Instant.parse("2026-11-25T12:00:00Z")); }

    private GeneradorGroq generador(Function<Contexto, Resultado> cliente) {
        return new GeneradorGroq(cliente, "modelo-demo", presupuesto, LIMITES, reloj);
    }
}
