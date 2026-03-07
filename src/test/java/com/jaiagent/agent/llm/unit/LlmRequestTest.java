package com.jaiagent.agent.llm.unit;

import com.jaiagent.agent.llm.domain.LlmRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LlmRequestTest {

    @Test
    void validate_rejects_missing_fields() {
        assertThrows(IllegalArgumentException.class, () -> new LlmRequest(null, "r", "openai:gpt").validate());
        assertThrows(IllegalArgumentException.class, () -> new LlmRequest("p", null, "openai:gpt").validate());
        assertThrows(IllegalArgumentException.class, () -> new LlmRequest("p", "r", null).validate());
    }

    @Test
    void validate_accepts_valid_request() {
        assertDoesNotThrow(() -> new LlmRequest("p", "r", "openai:gpt-4o").validate());
    }
}
