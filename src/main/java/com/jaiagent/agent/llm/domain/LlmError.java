package com.jaiagent.agent.llm.domain;

import com.dslplatform.json.CompiledJson;

@CompiledJson
public class LlmError {
    public String status;
    public String errorType;
    public String message;
    public String correlationId;

    public LlmError() {
    }

    public LlmError(String errorType, String message, String correlationId) {
        this.status = "error";
        this.errorType = errorType;
        this.message = message;
        this.correlationId = correlationId;
    }

    public static LlmError of(LlmErrorType type, String message, String correlationId) {
        return new LlmError(type.id(), message, correlationId);
    }
}
