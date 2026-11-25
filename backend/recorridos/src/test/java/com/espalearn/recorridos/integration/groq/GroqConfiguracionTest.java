package com.espalearn.recorridos.integration.groq;

import com.espalearn.recorridos.service.GeneradorFeedback;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class GroqConfiguracionTest {
    private final ApplicationContextRunner contexto = new ApplicationContextRunner()
            .withUserConfiguration(GroqConfiguracion.class)
            .withBean(ObjectMapper.class, ObjectMapper::new)
            .withBean(PresupuestoGroq.class, () -> mock(PresupuestoGroq.class))
            .withPropertyValues("espalearn.groq.model=openai/gpt-oss-20b", "espalearn.groq.timeout-ms=4000",
                    "espalearn.groq.max-completion-tokens=256", "espalearn.groq.daily-requests=12",
                    "espalearn.groq.daily-tokens=4096", "espalearn.groq.reserve-tokens=512");

    @Test void sinActivacionExplicitaNoSeCreaProveedorAunqueHayaClave() {
        contexto.withPropertyValues("espalearn.groq.api-key=clave-ficticia").run(c ->
                assertTrue(c.getBeansOfType(GeneradorFeedback.class).isEmpty()));
    }

    @Test void activarSinClaveConservaModoLocal() {
        contexto.withPropertyValues("espalearn.groq.enabled=true", "espalearn.groq.api-key=").run(c ->
                assertFalse(c.getBean(GeneradorFeedback.class).disponible()));
    }

    @Test void activacionValidaConstruyeClientePeroNoLoInvoca() {
        contexto.withPropertyValues("espalearn.groq.enabled=true", "espalearn.groq.api-key=clave-ficticia").run(c ->
                assertInstanceOf(GeneradorGroq.class, c.getBean(GeneradorFeedback.class)));
    }
}
