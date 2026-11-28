package com.farol.farol_backend.service.ai;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiProviderManagerBackoffTest {
    @Test
    void exponentialBackoffGrowsThenStopsAtSmallCap() {
        long[] expectedCaps = {100, 200, 400, 800, 1_000, 1_000, 1_000};
        for (int i = 0; i < expectedCaps.length; i++) {
            assertEquals(expectedCaps[i], AiProviderManager.limiteBackoffMs(i + 1));
        }
    }

    @Test
    void jitterAlwaysStaysWithinTheExponentialCap() {
        for (int failedAttempts = 1; failedAttempts <= 8; failedAttempts++) {
            long cap = AiProviderManager.limiteBackoffMs(failedAttempts);
            for (int sample = 0; sample < 25; sample++) {
                long delay = AiProviderManager.backoffComJitterMs(failedAttempts);
                assertTrue(delay >= 0 && delay <= cap);
            }
        }
    }
}
