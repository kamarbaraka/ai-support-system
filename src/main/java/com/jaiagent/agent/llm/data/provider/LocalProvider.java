package com.jaiagent.agent.llm.data.provider;

import com.dslplatform.json.CompiledJson;
import com.jaiagent.agent.llm.config.LlmConfiguration;
import com.jaiagent.agent.llm.data.transport.NettyHttpClient;
import com.jaiagent.agent.llm.domain.LlmError;
import com.jaiagent.agent.llm.domain.LlmRequest;
import com.jaiagent.agent.llm.domain.LlmResponse;
import com.jaiagent.agent.llm.util.ErrorMapper;
import com.jaiagent.agent.llm.util.JsonUtil;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public final class LocalProvider implements LlmProvider {
    private final NettyHttpClient http;
    private final LlmConfiguration.ProviderConfiguration cfg;

    public LocalProvider(NettyHttpClient http, LlmConfiguration.ProviderConfiguration cfg) {
        this.http = Objects.requireNonNull(http, "http");
        this.cfg = Objects.requireNonNull(cfg, "cfg");
    }

    @Override
    public CompletableFuture<LlmResponse> complete(LlmRequest request, String correlationId) {
        if (cfg.mockMode) {
            String output = "mock(local): " + request.prompt;
            return CompletableFuture.completedFuture(LlmResponse.success(request.model, output, 0L, 0L, correlationId));
        }

        String url = cfg.baseUrl.endsWith("/") ? cfg.baseUrl + "api/generate" : cfg.baseUrl + "/api/generate";
        Map<String, String> headers = new LinkedHashMap<>();
        if (cfg.apiKey != null && !cfg.apiKey.isBlank()) {
            headers.put("Authorization", "Bearer " + cfg.apiKey.trim());
        }

        long start = System.nanoTime();
        byte[] body = JsonUtil.toJsonBytes(LocalGenerateRequest.from(request));
        Duration timeout = cfg.timeout;

        return http.postJson(url, headers, body, timeout, correlationId)
                .handle((res, err) -> {
                    long latencyMs = (System.nanoTime() - start) / 1_000_000;
                    if (err != null) {
                        LlmError e = ErrorMapper.fromThrowable(err, correlationId);
                        return LlmResponse.error(request.model, e, latencyMs);
                    }
                    if (res.statusCode() < 200 || res.statusCode() >= 300) {
                        LlmError e = ErrorMapper.fromHttpStatus(res.statusCode(), correlationId);
                        return LlmResponse.error(request.model, e, latencyMs);
                    }
                    String output = LocalResponseParser.extractOutput(res.body());
                    return LlmResponse.success(request.model, output, 0L, latencyMs, correlationId);
                });
    }

    @CompiledJson
    public static final class LocalGenerateRequest {
        public final String model;
        public final String prompt;
        public final boolean stream;

        public LocalGenerateRequest(String model, String prompt, boolean stream) {
            this.model = model;
            this.prompt = prompt;
            this.stream = stream;
        }

        public static LocalGenerateRequest from(LlmRequest req) {
            String actualModel = req.model.contains(":") ? req.model.substring(req.model.indexOf(':') + 1) : req.model;
            String merged = (req.rules == null || req.rules.isBlank()) ? req.prompt : (req.rules + "\n\n" + req.prompt);
            return new LocalGenerateRequest(actualModel, merged, false);
        }
    }

    private static final class LocalResponseParser {
        private LocalResponseParser() {
        }

        static String extractOutput(byte[] body) {
            if (body == null || body.length == 0) {
                return "";
            }
            String s = new String(body, StandardCharsets.UTF_8);
            int idx = s.indexOf("\"response\"");
            if (idx < 0) {
                return s;
            }
            int colon = s.indexOf(':', idx);
            int firstQuote = s.indexOf('"', colon + 1);
            int secondQuote = firstQuote >= 0 ? s.indexOf('"', firstQuote + 1) : -1;
            if (firstQuote < 0 || secondQuote < 0) {
                return s;
            }
            return s.substring(firstQuote + 1, secondQuote);
        }
    }
}
