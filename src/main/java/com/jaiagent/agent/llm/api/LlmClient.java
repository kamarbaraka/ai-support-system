package com.jaiagent.agent.llm.api;

import com.jaiagent.agent.llm.domain.LlmResponse;

import java.util.concurrent.CompletableFuture;

public interface LlmClient {
    CompletableFuture<LlmResponse> complete(String prompt, String rules, String model);

    CompletableFuture<LlmResponse> complete(String prompt, String rules, String model, String correlationId);
}
