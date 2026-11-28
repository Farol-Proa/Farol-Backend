package com.farol.farol_backend.service.ai;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class AiProviderSpringInstantiationTest {
    @Test
    void springInstantiatesAllProvidersWithoutKeysOrNetworkCalls() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean(ObjectMapper.class, () -> new ObjectMapper());
            context.registerBean(MapaIaPrompt.class);
            context.registerBean(GeminiAiProvider.class,
                    () -> new GeminiAiProvider("", "gemini-test", 5, new ObjectMapper(),
                            context.getBean(MapaIaPrompt.class), null));
            context.registerBean(NvidiaAiProvider.class);
            context.registerBean(ZaiAiProvider.class);
            context.registerBean(OpenRouterAiProvider.class);

            context.refresh();

            assertNotNull(context.getBean(NvidiaAiProvider.class));
            assertNotNull(context.getBean(OpenRouterAiProvider.class));
            assertFalse(context.getBean(NvidiaAiProvider.class).estaDisponivel());
            assertFalse(context.getBean(OpenRouterAiProvider.class).estaDisponivel());
            assertFalse(context.getBean(ZaiAiProvider.class).estaDisponivel());
            assertEquals(List.of("glm-4.7-flash", "glm-4.5-flash"), context.getBean(ZaiAiProvider.class).getModels());
        }
    }
}
