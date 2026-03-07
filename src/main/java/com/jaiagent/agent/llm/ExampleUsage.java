package com.jaiagent.agent.llm;

import com.jaiagent.agent.llm.api.DefaultLlmClient;
import com.jaiagent.agent.llm.config.LlmConfiguration;
import com.jaiagent.agent.llm.util.JsonUtil;

public final class ExampleUsage {
    public static void main(String[] args) {
        LlmConfiguration configuration = LlmConfiguration.fromEnv();

        try (DefaultLlmClient client = new DefaultLlmClient(configuration)) {
            client.complete("Hello, my name is samson", "Respond in capital letters.", "gemini:gemini-2.5-flash")
                    .thenAccept(r -> System.out.println(JsonUtil.toJsonString(r)))
                    .join();
        }
    }
}
