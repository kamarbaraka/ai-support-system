package com.jaiagent.agent.llm.util;

import java.util.UUID;

public final class CorrelationId {
    public static final String HEADER = "X-Correlation-ID";

    private CorrelationId() {
    }

    public static String newId() {
        return UUID.randomUUID().toString();
    }

    public static String normalize(String correlationId) {
        if (correlationId == null || correlationId.isBlank()) {
            return newId();
        }
        return correlationId.trim();
    }
}
