package com.jaiagent.agent.llm.domain;

import java.util.Locale;

public enum ModelProvider {
    OPENAI("openai"),
    ANTHROPIC("anthropic"),
    LOCAL("local"),
    GEMINI("gemini");

    private final String id;

    ModelProvider(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static ModelProvider fromModel(String model) {
        if (model == null || model.isBlank()) {
            throw new IllegalArgumentException("model is required");
        }
        int idx = model.indexOf(':');
        String prefix = (idx >= 0 ? model.substring(0, idx) : model).trim();
        if (prefix.isEmpty()) {
            throw new IllegalArgumentException("model provider prefix is required");
        }
        String normalized = prefix.toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "openai" -> OPENAI;
            case "anthropic" -> ANTHROPIC;
            case "local" -> LOCAL;
            case "gemini", "google" -> GEMINI;
            default -> throw new IllegalArgumentException("unsupported model provider: " + prefix);
        };
    }
}
