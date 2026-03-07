package com.jaiagent.agent.llm.data.provider;

import com.dslplatform.json.CompiledJson;
import com.jaiagent.agent.llm.config.LlmConfiguration;
import com.jaiagent.agent.llm.data.transport.NettyHttpClient;
import com.jaiagent.agent.llm.domain.LlmError;
import com.jaiagent.agent.llm.domain.LlmRequest;
import com.jaiagent.agent.llm.domain.LlmResponse;
import com.jaiagent.agent.llm.util.ErrorMapper;
import com.jaiagent.agent.llm.util.JsonUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public final class AnthropicProvider implements LlmProvider {
    private static final Logger log = LoggerFactory.getLogger(AnthropicProvider.class);

    private final NettyHttpClient http;
    private final LlmConfiguration.ProviderConfiguration cfg;

    public AnthropicProvider(NettyHttpClient http, LlmConfiguration.ProviderConfiguration cfg) {
        this.http = Objects.requireNonNull(http, "http");
        this.cfg = Objects.requireNonNull(cfg, "cfg");
    }

    @Override
    public CompletableFuture<LlmResponse> complete(LlmRequest request, String correlationId) {
        if (cfg.mockMode) {
            String output = "mock(anthropic): " + request.prompt;
            return CompletableFuture.completedFuture(LlmResponse.success(request.model, output, 0L, 0L, correlationId));
        }

        String url = cfg.baseUrl.endsWith("/") ? cfg.baseUrl + "v1/messages" : cfg.baseUrl + "/v1/messages";
        Map<String, String> headers = new LinkedHashMap<>();
        if (cfg.apiKey != null && !cfg.apiKey.isBlank()) {
            headers.put("x-api-key", cfg.apiKey.trim());
        }
        headers.put("anthropic-version", "2023-06-01");

        long start = System.nanoTime();
        byte[] body = JsonUtil.toJsonBytes(AnthropicRequest.from(request));
        Duration timeout = cfg.timeout;

        return http.postJson(url, headers, body, timeout, correlationId)
                .handle((res, err) -> {
                    long latencyMs = (System.nanoTime() - start) / 1_000_000;
                    if (err != null) {
                        LlmError e = ErrorMapper.fromThrowable(err, correlationId);
                        log.warn("severity=WARN component=AnthropicProvider correlationId={} message=request_failed", correlationId);
                        return LlmResponse.error(request.model, e, latencyMs);
                    }
                    if (res.statusCode() < 200 || res.statusCode() >= 300) {
                        LlmError e = ErrorMapper.fromHttpStatus(res.statusCode(), correlationId);
                        return LlmResponse.error(request.model, e, latencyMs);
                    }
                    String output = AnthropicResponseParser.extractOutput(res.body());
                    long tokens = AnthropicResponseParser.extractTokens(res.body());
                    return LlmResponse.success(request.model, output, tokens, latencyMs, correlationId);
                });
    }

    @CompiledJson
    public static final class AnthropicRequest {
        public final String model;
        public final String system;
        public final List<Message> messages;
        public final int max_tokens;

        public AnthropicRequest(String model, String system, List<Message> messages, int max_tokens) {
            this.model = model;
            this.system = system;
            this.messages = messages;
            this.max_tokens = max_tokens;
        }

        public static AnthropicRequest from(LlmRequest req) {
            String actualModel = req.model.contains(":") ? req.model.substring(req.model.indexOf(':') + 1) : req.model;
            return new AnthropicRequest(
                    actualModel,
                    req.rules == null ? "" : req.rules,
                    List.of(new Message("user", req.prompt)),
                    1024
            );
        }

        @CompiledJson
        public static final class Message {
            public final String role;
            public final String content;

            public Message(String role, String content) {
                this.role = role;
                this.content = content;
            }
        }
    }

    private static final class AnthropicResponseParser {
        private AnthropicResponseParser() {
        }

        static String extractOutput(byte[] body) {
            if (body == null || body.length == 0) {
                return "";
            }
            String s = new String(body, StandardCharsets.UTF_8);
            int idx = s.indexOf("\"text\"");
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

        static long extractTokens(byte[] body) {
            if (body == null || body.length == 0) {
                return 0L;
            }
            String s = new String(body, StandardCharsets.UTF_8);
            int idx = s.indexOf("\"input_tokens\"");
            if (idx < 0) {
                return 0L;
            }
            int colon = s.indexOf(':', idx);
            int end = colon >= 0 ? findNumberEnd(s, colon + 1) : -1;
            if (colon < 0 || end < 0) {
                return 0L;
            }
            try {
                return Long.parseLong(s.substring(colon + 1, end).trim());
            } catch (NumberFormatException e) {
                return 0L;
            }
        }

        private static int findNumberEnd(String s, int start) {
            int i = start;
            while (i < s.length() && (s.charAt(i) == ' ' || s.charAt(i) == '\n' || s.charAt(i) == '\r' || s.charAt(i) == '\t')) {
                i++;
            }
            int j = i;
            while (j < s.length() && Character.isDigit(s.charAt(j))) {
                j++;
            }
            return j;
        }
    }
}
