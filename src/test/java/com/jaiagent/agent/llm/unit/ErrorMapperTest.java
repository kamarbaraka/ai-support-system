package com.jaiagent.agent.llm.unit;

import com.jaiagent.agent.llm.domain.LlmErrorType;
import com.jaiagent.agent.llm.util.ErrorMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ErrorMapperTest {

    @Test
    void maps_validation_exception_to_validation_error() {
        var error = ErrorMapper.fromThrowable(new IllegalArgumentException("bad"), "cid");
        assertEquals("error", error.status);
        assertEquals(LlmErrorType.VALIDATION.id(), error.errorType);
        assertEquals("bad", error.message);
        assertEquals("cid", error.correlationId);
    }

    @Test
    void maps_http_status_401_to_authorization_error() {
        var error = ErrorMapper.fromHttpStatus(401, "cid");
        assertEquals(LlmErrorType.AUTHORIZATION.id(), error.errorType);
    }

    @Test
    void maps_http_status_500_to_system_error() {
        var error = ErrorMapper.fromHttpStatus(500, "cid");
        assertEquals(LlmErrorType.SYSTEM.id(), error.errorType);
    }
}
