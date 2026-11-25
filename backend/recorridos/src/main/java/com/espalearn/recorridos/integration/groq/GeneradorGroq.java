package com.espalearn.recorridos.integration.groq;

import com.espalearn.recorridos.integration.groq.ClienteGroq.*;
import com.espalearn.recorridos.integration.groq.PresupuestoGroq.Limites;
import com.espalearn.recorridos.service.GeneradorFeedback;
import com.espalearn.recorridos.service.SelectorContextoFeedback.Contexto;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.concurrent.Semaphore;
import java.util.function.Function;

/** Adaptador del puerto F3: ninguna respuesta o permiso ausente se convierte en un reintento. */
final class GeneradorGroq implements GeneradorFeedback {
    private final Function<Contexto, Resultado> cliente;
    private final String modelo;
    private final PresupuestoGroq presupuesto;
    private final Limites limites;
    private final Clock reloj;
    private final Semaphore cupo = new Semaphore(1);
    // Sólo se consulta y actualiza mientras se tiene el permiso de la instancia.
    private Instant noAntes = Instant.MIN;

    GeneradorGroq(Function<Contexto, Resultado> cliente, String modelo, PresupuestoGroq presupuesto,
            Limites limites, Clock reloj) {
        this.cliente = cliente;
        this.modelo = modelo;
        this.presupuesto = presupuesto;
        this.limites = limites;
        this.reloj = reloj;
    }

    @Override public Optional<Borrador> generar(Contexto contexto) {
        if (!cupo.tryAcquire()) { return Optional.empty(); }
        try {
            Instant ahora = reloj.instant();
            if (ahora.isBefore(noAntes)) { return Optional.empty(); }
            var reserva = presupuesto.reservar(LocalDate.ofInstant(ahora, ZoneOffset.UTC), limites);
            if (reserva.isEmpty()) { return Optional.empty(); }

            Resultado resultado = cliente.apply(contexto);
            if (resultado instanceof Fallo fallo) {
                if (fallo.motivo() == Motivo.CUOTA) {
                    noAntes = pausaHasta(reloj.instant(), fallo.retryAfter());
                }
                reconciliar(reserva.get(), fallo.uso());
                return Optional.empty();
            }
            Frase frase = (Frase) resultado;
            reconciliar(reserva.get(), frase.uso());
            return Optional.of(new Borrador(frase.texto(), modelo));
        } finally {
            // Un fallo sin métricas conserva la reserva en SQL; el siguiente cierre no hereda el permiso.
            cupo.release();
        }
    }

    private void reconciliar(PresupuestoGroq.Reserva reserva, Optional<Uso> uso) {
        uso.ifPresent(medicion -> presupuesto.reconciliar(reserva, medicion.total()));
    }

    private static Instant pausaHasta(Instant ahora, Optional<String> retryAfter) {
        Instant minimo = ahora.plusSeconds(1);
        if (retryAfter.isPresent()) {
            String valor = retryAfter.get().strip();
            try {
                long segundos = Long.parseLong(valor);
                if (segundos >= 0) {
                    try { return ahora.plusSeconds(Math.max(1, segundos)); }
                    catch (DateTimeException | ArithmeticException fueraDeRango) { return Instant.MAX; }
                }
            } catch (NumberFormatException noEsUnNumero) {
                try {
                    Instant fecha = ZonedDateTime.parse(valor, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
                    return fecha.isAfter(minimo) ? fecha : minimo;
                } catch (DateTimeParseException noEsUnaFecha) { /* usar valor de respaldo */ }
            }
        }
        return ahora.plusSeconds(60);
    }
}
