package com.jaiagent.agent.llm.data.provider;

public interface ProviderResponseParser {
    String extractTextOutput(byte[] responseBody);

    long extractTokensUsed(byte[] responseBody);
}
