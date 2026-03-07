package com.jaiagent.agent.llm.api;

import com.jaiagent.agent.llm.config.LlmConfiguration;
import com.jaiagent.agent.llm.data.provider.AnthropicProvider;
import com.jaiagent.agent.llm.data.provider.GeminiProvider;
import com.jaiagent.agent.llm.data.provider.LlmProvider;
import com.jaiagent.agent.llm.data.provider.LocalProvider;
import com.jaiagent.agent.llm.data.provider.OpenAiProvider;
import com.jaiagent.agent.llm.data.transport.NettyHttpClient;
import com.jaiagent.agent.llm.domain.LlmError;
import com.jaiagent.agent.llm.domain.LlmRequest;
import com.jaiagent.agent.llm.domain.LlmResponse;
import com.jaiagent.agent.llm.domain.ModelProvider;
import com.jaiagent.agent.llm.util.AsyncRetry;
import com.jaiagent.agent.llm.util.CorrelationId;
import com.jaiagent.agent.llm.util.ErrorMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

public final class DefaultLlmClient implements LlmClient, AutoCloseable {
    private static final Logger log = LoggerFactory.getLogger(DefaultLlmClient.class);

    private final NettyHttpClient httpClient;
    private final Map<ModelProvider, LlmProvider> providers;
    private final ScheduledExecutorService scheduler;
    private final AsyncRetry retry;

    public DefaultLlmClient(LlmConfiguration configuration) {
        this(configuration, new NettyHttpClient(), Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "llm-retry-scheduler");
            t.setDaemon(true);
            return t;
        }));
    }

    public DefaultLlmClient(LlmConfiguration configuration, NettyHttpClient httpClient, ScheduledExecutorService scheduler) {
        Objects.requireNonNull(configuration, "configuration");
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.retry = new AsyncRetry(configuration.retryPolicy, scheduler);

        Map<ModelProvider, LlmProvider> map = new EnumMap<>(ModelProvider.class);
        map.put(ModelProvider.OPENAI, new OpenAiProvider(httpClient, configuration.openAi));
        map.put(ModelProvider.ANTHROPIC, new AnthropicProvider(httpClient, configuration.anthropic));
        map.put(ModelProvider.LOCAL, new LocalProvider(httpClient, configuration.local));
        map.put(ModelProvider.GEMINI, new GeminiProvider(httpClient, configuration.gemini));
        this.providers = Map.copyOf(map);
    }

    @Override
    public CompletableFuture<LlmResponse> complete(String prompt, String rules, String model) {
        return complete(prompt, rules, model, null);
    }

    @Override
    public CompletableFuture<LlmResponse> complete(String prompt, String rules, String model, String correlationId) {
        String cid = CorrelationId.normalize(correlationId);
        long start = System.nanoTime();

        try {
            LlmRequest req = new LlmRequest(prompt, rules, model);
            req.validate();

            ModelProvider provider = ModelProvider.fromModel(model);
            LlmProvider llmProvider = providers.get(provider);
            if (llmProvider == null) {
                long latencyMs = (System.nanoTime() - start) / 1_000_000;
                LlmError e = ErrorMapper.fromThrowable(new IllegalArgumentException("unsupported provider: " + provider), cid);
                return CompletableFuture.completedFuture(LlmResponse.error(model, e, latencyMs));
            }

            log.info("severity=INFO component=DefaultLlmClient correlationId={} message=llm_request_started model={}", cid, model);

            return retry.execute(
                    () -> llmProvider.complete(req, cid),
                    (value, error) -> {
                        if (error != null) {
                            return true;
                        }
                        if (value == null) {
                            return true;
                        }
                        return "error".equals(value.status) && value.error != null && "network".equals(value.error.errorType);
                    }
            ).whenComplete((r, t) -> {
                long latencyMs = (System.nanoTime() - start) / 1_000_000;
                if (t != null) {
                    log.warn("severity=WARN component=DefaultLlmClient correlationId={} message=llm_request_failed latencyMs={} error={} ", cid, latencyMs, t.toString());
                } else {
                    log.info("severity=INFO component=DefaultLlmClient correlationId={} message=llm_request_finished latencyMs={} status={}", cid, latencyMs, r != null ? r.status : "unknown");
                }
            });
        } catch (Throwable t) {
            long latencyMs = (System.nanoTime() - start) / 1_000_000;
            LlmError e = ErrorMapper.fromThrowable(t, cid);
            return CompletableFuture.completedFuture(LlmResponse.error(model, e, latencyMs));
        }
    }

    @Override
    public void close() {
        scheduler.shutdown();
        httpClient.close();
    }
}
