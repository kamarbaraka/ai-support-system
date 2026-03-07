package com.jaiagent.agent.llm.util;

import com.jaiagent.agent.llm.domain.LlmError;
import com.jaiagent.agent.llm.domain.LlmErrorType;

public final class ErrorMapper {
    private ErrorMapper() {
    }

    public static LlmError fromThrowable(Throwable t, String correlationId) {
        if (t == null) {
            return LlmError.of(LlmErrorType.UNKNOWN, "Unexpected error.", correlationId);
        }
        if (t instanceof IllegalArgumentException) {
            return LlmError.of(LlmErrorType.VALIDATION, t.getMessage(), correlationId);
        }
        return LlmError.of(LlmErrorType.NETWORK, "Unable to reach AI service. Please try again shortly.", correlationId);
    }

    public static LlmError fromHttpStatus(int statusCode, String correlationId) {
        if (statusCode == 401 || statusCode == 403) {
            return LlmError.of(LlmErrorType.AUTHORIZATION, "Not authorized to access AI service.", correlationId);
        }
        if (statusCode >= 400 && statusCode < 500) {
            return LlmError.of(LlmErrorType.VALIDATION, "Invalid request to AI service.", correlationId);
        }
        if (statusCode >= 500) {
            return LlmError.of(LlmErrorType.SYSTEM, "AI service is currently unavailable. Please try again shortly.", correlationId);
        }
        return LlmError.of(LlmErrorType.UNKNOWN, "Unexpected AI service response.", correlationId);
    }
}
