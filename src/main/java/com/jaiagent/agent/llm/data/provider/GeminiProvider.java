package com.jaiagent.agent.llm.data.provider;

import com.dslplatform.json.CompiledJson;
import com.dslplatform.json.DslJson;
import com.jaiagent.agent.llm.config.LlmConfiguration;
import com.jaiagent.agent.llm.data.transport.NettyHttpClient;
import com.jaiagent.agent.llm.domain.LlmError;
import com.jaiagent.agent.llm.domain.LlmRequest;
import com.jaiagent.agent.llm.domain.LlmResponse;
import com.jaiagent.agent.llm.util.ErrorMapper;
import com.jaiagent.agent.network.DslJsonProvider;
import com.jaiagent.agent.network.NettyHttpClientProvider;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.http.DefaultFullHttpRequest;
import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpHeaderValues;
import io.netty.handler.codec.http.HttpMethod;
import io.netty.handler.codec.http.HttpVersion;
import io.netty.util.concurrent.Future;
import io.netty.util.concurrent.Promise;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public final class GeminiProvider implements LlmProvider {
    private final NettyHttpClient http;
    private final LlmConfiguration.ProviderConfiguration cfg;
    private final DslJson<Object> dslJson;

    public GeminiProvider(NettyHttpClient http, LlmConfiguration.ProviderConfiguration cfg) {
        this.http = Objects.requireNonNull(http, "http");
        this.cfg = Objects.requireNonNull(cfg, "cfg");
        this.dslJson = DslJsonProvider.getInstance();
    }

    @Override
    public CompletableFuture<LlmResponse> complete(LlmRequest request, String correlationId) {
        if (cfg.mockMode) {
            String output = "mock(gemini): " + request.prompt;
            return CompletableFuture.completedFuture(LlmResponse.success(request.model, output, 0L, 0L, correlationId));
        }

        String modelId = request.model.contains(":") ? request.model.substring(request.model.indexOf(':') + 1) : request.model;
        String base = cfg.baseUrl.endsWith("/") ? cfg.baseUrl.substring(0, cfg.baseUrl.length() - 1) : cfg.baseUrl;

        if (cfg.apiKey == null || cfg.apiKey.isBlank()) {
            LlmError e = ErrorMapper.fromThrowable(new IllegalArgumentException("Missing Gemini API key"), correlationId);
            return CompletableFuture.completedFuture(LlmResponse.error(request.model, e, 0L));
        }

        String url = base + "/v1beta/models/" + modelId + ":generateContent?key=" + cfg.apiKey.trim();

        long start = System.nanoTime();
        byte[] body = toJsonBytes(GeminiGenerateContentRequest.from(request));
        Duration timeout = cfg.timeout;

        return send(url, body, timeout, correlationId)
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

                    byte[] responseBody = res.body();
                    String output = GeminiResponseParser.extractOutput(responseBody);
                    long tokens = GeminiResponseParser.extractTokens(responseBody);
                    return LlmResponse.success(request.model, output, tokens, latencyMs, correlationId);
                });
    }

    private CompletableFuture<HttpResult> send(String url, byte[] jsonBody, Duration timeout, String correlationId) {
        Objects.requireNonNull(url, "url");

        java.net.URI uri = java.net.URI.create(url);
        String host = uri.getHost();
        int port = uri.getPort();
        if (port == -1) {
            port = "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
        }
        String path = uri.getRawPath();
        if (path == null || path.isEmpty()) {
            path = "/";
        }
        if (uri.getRawQuery() != null && !uri.getRawQuery().isEmpty()) {
            path = path + "?" + uri.getRawQuery();
        }

        ByteBuf content = Unpooled.wrappedBuffer(jsonBody != null ? jsonBody : "{}".getBytes(StandardCharsets.UTF_8));
        DefaultFullHttpRequest req = new DefaultFullHttpRequest(HttpVersion.HTTP_1_1, HttpMethod.POST, path, content);
        req.headers().set(HttpHeaderNames.HOST, host);
        req.headers().set(HttpHeaderNames.CONNECTION, HttpHeaderValues.CLOSE);
        req.headers().set(HttpHeaderNames.ACCEPT, HttpHeaderValues.APPLICATION_JSON);
        req.headers().set(HttpHeaderNames.CONTENT_TYPE, HttpHeaderValues.APPLICATION_JSON);
        req.headers().setInt(HttpHeaderNames.CONTENT_LENGTH, content.readableBytes());
        req.headers().set(com.jaiagent.agent.llm.util.CorrelationId.HEADER, correlationId);

        CompletableFuture<HttpResult> future = new CompletableFuture<>();
        try {
            NettyHttpClientProvider provider = new NettyHttpClientProvider(http.eventLoopGroup());
            Promise<FullHttpResponse> promise = provider.sendRequest(host, path, port, req);

            promise.addListener((Future<FullHttpResponse> f) -> {
                if (!f.isSuccess()) {
                    future.completeExceptionally(f.cause());
                    return;
                }
                FullHttpResponse resp = f.getNow();
                try {
                    byte[] bytes = new byte[resp.content().readableBytes()];
                    resp.content().readBytes(bytes);
                    future.complete(new HttpResult(resp.status().code(), bytes));
                } finally {
                    resp.release();
                }
            });

            http.eventLoopGroup().schedule(() -> future.completeExceptionally(new java.util.concurrent.TimeoutException("timeout")), timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            future.completeExceptionally(e);
        }
        return future;
    }

    private byte[] toJsonBytes(Object value) {
        try {
            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream(256);
            dslJson.serialize(value, baos);
            return baos.toByteArray();
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Unable to serialize JSON", e);
        }
    }

    private record HttpResult(int statusCode, byte[] body) {
    }

    @CompiledJson
    public static final class GeminiGenerateContentRequest {
        public final List<Content> contents;

        public GeminiGenerateContentRequest(List<Content> contents) {
            this.contents = contents;
        }

        public static GeminiGenerateContentRequest from(LlmRequest req) {
            String merged = (req.rules == null || req.rules.isBlank()) ? req.prompt : (req.rules + "\n\n" + req.prompt);
            return new GeminiGenerateContentRequest(List.of(new Content(List.of(new Part(merged)))));
        }

        @CompiledJson
        public static final class Content {
            public final List<Part> parts;

            public Content(List<Part> parts) {
                this.parts = parts;
            }
        }

        @CompiledJson
        public static final class Part {
            public final String text;

            public Part(String text) {
                this.text = text;
            }
        }
    }

    private static final class GeminiResponseParser {
        private GeminiResponseParser() {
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
            int idx = s.indexOf("\"totalTokenCount\"");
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
