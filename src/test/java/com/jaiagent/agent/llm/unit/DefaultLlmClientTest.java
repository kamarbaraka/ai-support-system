package com.jaiagent.agent.llm.unit;

import com.jaiagent.agent.llm.api.DefaultLlmClient;
import com.jaiagent.agent.llm.config.LlmConfiguration;
import com.jaiagent.agent.llm.data.transport.NettyHttpClient;
import com.jaiagent.agent.llm.domain.LlmResponse;
import com.jaiagent.agent.llm.util.RetryPolicy;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class DefaultLlmClientTest {

    @Test
    void complete_returns_success_in_mock_mode() {
        var providerCfg = new LlmConfiguration.ProviderConfiguration("http://example", "", Duration.ofSeconds(1), true);
        var cfg = new LlmConfiguration(providerCfg, providerCfg, providerCfg, providerCfg, new RetryPolicy(0, Duration.ZERO, Duration.ZERO));

        try (DefaultLlmClient client = new DefaultLlmClient(cfg, new NettyHttpClient(), Executors.newSingleThreadScheduledExecutor())) {
            LlmResponse res = client.complete("hi", "rule", "openai:gpt-4o", "cid").join();
            assertNotNull(res);
            assertEquals("success", res.status);
            assertEquals("cid", res.correlationId);
        }
    }
}
