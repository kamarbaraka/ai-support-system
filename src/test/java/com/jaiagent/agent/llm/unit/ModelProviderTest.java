package com.jaiagent.agent.llm.unit;

import com.jaiagent.agent.llm.domain.ModelProvider;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ModelProviderTest {

    @Test
    void parses_provider_prefix() {
        assertEquals(ModelProvider.OPENAI, ModelProvider.fromModel("openai:gpt-4o"));
        assertEquals(ModelProvider.ANTHROPIC, ModelProvider.fromModel("anthropic:claude-3"));
        assertEquals(ModelProvider.LOCAL, ModelProvider.fromModel("local:llama3"));
        assertEquals(ModelProvider.GEMINI, ModelProvider.fromModel("gemini:gemini-2.5-flash"));
        assertEquals(ModelProvider.GEMINI, ModelProvider.fromModel("google:gemini-2.5-flash"));
    }

    @Test
    void rejects_unknown_provider() {
        assertThrows(IllegalArgumentException.class, () -> ModelProvider.fromModel("foo:bar"));
    }
}
