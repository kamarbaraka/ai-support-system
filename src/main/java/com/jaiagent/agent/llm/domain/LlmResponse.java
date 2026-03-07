package com.jaiagent.agent.llm.domain;

import com.dslplatform.json.CompiledJson;

@CompiledJson
public class LlmResponse {
    public String status;
    public String model;
    public String output;
    public long tokensUsed;
    public long latencyMs;
    public String correlationId;
    public LlmError error;

    public LlmResponse() {
    }

    private LlmResponse(
            String status,
            String model,
            String output,
            long tokensUsed,
            long latencyMs,
            String correlationId,
            LlmError error
    ) {
        this.status = status;
        this.model = model;
        this.output = output;
        this.tokensUsed = tokensUsed;
        this.latencyMs = latencyMs;
        this.correlationId = correlationId;
        this.error = error;
    }

    public static LlmResponse success(String model, String output, long tokensUsed, long latencyMs, String correlationId) {
        return new LlmResponse("success", model, output, tokensUsed, latencyMs, correlationId, null);
    }

    public static LlmResponse error(String model, LlmError error, long latencyMs) {
        return new LlmResponse("error", model, null, 0L, latencyMs, error != null ? error.correlationId : null, error);
    }
}
