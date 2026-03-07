package com.jaiagent.agent.llm.config;

import com.jaiagent.agent.llm.util.RetryPolicy;

import java.time.Duration;
import java.util.Objects;

public final class LlmConfiguration {
    public final ProviderConfiguration openAi;
    public final ProviderConfiguration anthropic;
    public final ProviderConfiguration local;
    public final ProviderConfiguration gemini;

    public final RetryPolicy retryPolicy;

    public LlmConfiguration(
            ProviderConfiguration openAi,
            ProviderConfiguration anthropic,
            ProviderConfiguration local,
            ProviderConfiguration gemini,
            RetryPolicy retryPolicy
    ) {
        this.openAi = Objects.requireNonNull(openAi, "openAi");
        this.anthropic = Objects.requireNonNull(anthropic, "anthropic");
        this.local = Objects.requireNonNull(local, "local");
        this.gemini = Objects.requireNonNull(gemini, "gemini");
        this.retryPolicy = Objects.requireNonNull(retryPolicy, "retryPolicy");
    }

    public static LlmConfiguration fromEnv() {
        ProviderConfiguration openAi = ProviderConfiguration.fromEnv(
                "LLM_OPENAI_BASE_URL",
                "LLM_OPENAI_API_KEY",
                "LLM_OPENAI_TIMEOUT_MS"
        );
        ProviderConfiguration anthropic = ProviderConfiguration.fromEnv(
                "LLM_ANTHROPIC_BASE_URL",
                "LLM_ANTHROPIC_API_KEY",
                "LLM_ANTHROPIC_TIMEOUT_MS"
        );
        ProviderConfiguration local = ProviderConfiguration.fromEnv(
                "LLM_LOCAL_BASE_URL",
                "LLM_LOCAL_API_KEY",
                "LLM_LOCAL_TIMEOUT_MS"
        );
        ProviderConfiguration gemini = ProviderConfiguration.fromEnv(
                "LLM_GEMINI_BASE_URL",
                "LLM_GEMINI_API_KEY",
                "LLM_GEMINI_TIMEOUT_MS"
        );

        int maxRetries = parseIntEnv("LLM_MAX_RETRIES", 3);
        Duration base = Duration.ofMillis(parseLongEnv("LLM_RETRY_BASE_BACKOFF_MS", 100));
        Duration max = Duration.ofMillis(parseLongEnv("LLM_RETRY_MAX_BACKOFF_MS", 2000));

        return new LlmConfiguration(openAi, anthropic, local, gemini, new RetryPolicy(maxRetries, base, max));
    }

    private static int parseIntEnv(String key, int defaultValue) {
        String v = System.getenv(key);
        if (v == null || v.isBlank()) {
            return defaultValue;
        }
        return Integer.parseInt(v.trim());
    }

    private static long parseLongEnv(String key, long defaultValue) {
        String v = System.getenv(key);
        if (v == null || v.isBlank()) {
            return defaultValue;
        }
        return Long.parseLong(v.trim());
    }

    public static final class ProviderConfiguration {
        public final String baseUrl;
        public final String apiKey;
        public final Duration timeout;
        public final boolean mockMode;

        public ProviderConfiguration(String baseUrl, String apiKey, Duration timeout, boolean mockMode) {
            this.baseUrl = Objects.requireNonNull(baseUrl, "baseUrl");
            this.apiKey = apiKey;
            this.timeout = Objects.requireNonNull(timeout, "timeout");
            this.mockMode = mockMode;
        }

        public static ProviderConfiguration fromEnv(
                String baseUrlKey,
                String apiKeyKey,
                String timeoutKey
        ) {
            String baseUrl = requireEnv(baseUrlKey);
            String apiKey = System.getenv(apiKeyKey);
            long timeoutMs = parseLongEnv(timeoutKey, 10_000);
            boolean mockMode = Boolean.parseBoolean(envOrDefault("LLM_MOCK_MODE", "false"));
            return new ProviderConfiguration(baseUrl, apiKey, Duration.ofMillis(timeoutMs), mockMode);
        }

        private static String requireEnv(String key) {
            String v = System.getenv(key);
            if (v == null || v.isBlank()) {
                throw new IllegalStateException("Missing required configuration: " + key);
            }
            return v.trim();
        }

        private static String envOrDefault(String key, String defaultValue) {
            String v = System.getenv(key);
            if (v == null || v.isBlank()) {
                return defaultValue;
            }
            return v.trim();
        }
    }
}
