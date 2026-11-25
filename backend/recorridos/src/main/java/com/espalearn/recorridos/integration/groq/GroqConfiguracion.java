package com.espalearn.recorridos.integration.groq;

import com.espalearn.recorridos.integration.groq.ClienteGroq.Configuracion;
import com.espalearn.recorridos.integration.groq.PresupuestoGroq.Limites;
import com.espalearn.recorridos.service.GeneradorFeedback;
import com.espalearn.recorridos.service.SelectorContextoFeedback.Contexto;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "espalearn.groq", name = "enabled", havingValue = "true")
class GroqConfiguracion {
    @Bean GeneradorFeedback generadorGroq(ObjectMapper json, PresupuestoGroq presupuesto,
            @Value("${espalearn.groq.api-key:}") String clave,
            @Value("${espalearn.groq.model}") String modelo,
            @Value("${espalearn.groq.max-completion-tokens}") String maxGenerados,
            @Value("${espalearn.groq.timeout-ms}") String timeoutMs,
            @Value("${espalearn.groq.daily-requests}") String solicitudesDia,
            @Value("${espalearn.groq.daily-tokens}") String tokensDia,
            @Value("${espalearn.groq.reserve-tokens}") String tokensReserva) {
        try {
            var config = new Configuracion(modelo, Integer.parseInt(maxGenerados),
                    Duration.ofMillis(Long.parseLong(timeoutMs)));
            var limites = new Limites(Integer.parseInt(solicitudesDia), Integer.parseInt(tokensDia),
                    Integer.parseInt(tokensReserva));
            if (limites.reservaTokens() <= config.maxTokensGenerados()) {
                throw new IllegalArgumentException("La reserva debe incluir la entrada");
            }
            var cliente = new ClienteGroq(json, clave, config);
            return new GeneradorGroq(cliente::generar, modelo, presupuesto, limites, Clock.systemUTC());
        } catch (IllegalArgumentException e) {
            LoggerFactory.getLogger(GroqConfiguracion.class).warn("Groq no disponible: revisar configuración de F3.");
            return new GeneradorFeedback() {
                @Override public boolean disponible() { return false; }
                @Override public Optional<Borrador> generar(Contexto contexto) { return Optional.empty(); }
            };
        }
    }
}
