package com.jaiagent.agent.llm.data.provider;

import com.jaiagent.agent.llm.domain.LlmRequest;
import com.jaiagent.agent.llm.domain.LlmResponse;

import java.util.concurrent.CompletableFuture;

public interface LlmProvider {
    CompletableFuture<LlmResponse> complete(LlmRequest request, String correlationId);
}
