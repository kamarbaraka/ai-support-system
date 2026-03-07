package com.jaiagent.agent.llm.data.transport;

import com.jaiagent.agent.llm.util.CorrelationId;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.MultiThreadIoEventLoopGroup;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.epoll.EpollIoHandler;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.http.DefaultFullHttpRequest;
import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.handler.codec.http.HttpClientCodec;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpHeaderValues;
import io.netty.handler.codec.http.HttpMethod;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.handler.codec.http.HttpVersion;
import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.SslContextBuilder;
import io.netty.handler.ssl.SslHandler;
import io.netty.handler.timeout.ReadTimeoutHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public final class NettyHttpClient implements AutoCloseable {
    private static final Logger log = LoggerFactory.getLogger(NettyHttpClient.class);
    private static final int LOG_BODY_MAX_CHARS = 1024;

    private final EventLoopGroup group;

    public NettyHttpClient() {
        this(new MultiThreadIoEventLoopGroup(1, EpollIoHandler.newFactory()));
    }

    public NettyHttpClient(EventLoopGroup group) {
        this.group = Objects.requireNonNull(group, "group");
    }

    public EventLoopGroup eventLoopGroup() {
        return group;
    }

    public CompletableFuture<HttpResult> postJson(
            String url,
            Map<String, String> headers,
            byte[] jsonBody,
            Duration timeout,
            String correlationId
    ) {
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(timeout, "timeout");
        String cid = CorrelationId.normalize(correlationId);

        URI uri = URI.create(url);
        boolean tls = "https".equalsIgnoreCase(uri.getScheme());
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            CompletableFuture<HttpResult> f = new CompletableFuture<>();
            f.completeExceptionally(new IllegalArgumentException("Invalid URL host: " + url));
            return f;
        }
        int port = uri.getPort();
        if (port == -1) {
            port = tls ? 443 : 80;
        }
        final int resolvedPort = port;
        String path = uri.getRawPath();
        if (path == null || path.isEmpty()) {
            path = "/";
        }
        if (uri.getRawQuery() != null && !uri.getRawQuery().isEmpty()) {
            path = path + "?" + uri.getRawQuery();
        }

        Map<String, String> requestHeaders = new LinkedHashMap<>();
        requestHeaders.put(HttpHeaderNames.HOST.toString(), host);
        requestHeaders.put(HttpHeaderNames.CONNECTION.toString(), HttpHeaderValues.CLOSE.toString());
        requestHeaders.put(HttpHeaderNames.ACCEPT.toString(), HttpHeaderValues.APPLICATION_JSON.toString());
        requestHeaders.put(HttpHeaderNames.CONTENT_TYPE.toString(), HttpHeaderValues.APPLICATION_JSON.toString());
        requestHeaders.put(CorrelationId.HEADER, cid);
        if (headers != null) {
            requestHeaders.putAll(headers);
        }

        byte[] body = jsonBody != null ? jsonBody : "{}".getBytes(StandardCharsets.UTF_8);
        ByteBuf content = Unpooled.wrappedBuffer(body);

        DefaultFullHttpRequest req = new DefaultFullHttpRequest(HttpVersion.HTTP_1_1, HttpMethod.POST, path, content);
        req.headers().setInt(HttpHeaderNames.CONTENT_LENGTH, body.length);
        for (Map.Entry<String, String> e : requestHeaders.entrySet()) {
            if (e.getKey() != null && e.getValue() != null) {
                req.headers().set(e.getKey(), e.getValue());
            }
        }

        log.info(
                "severity=INFO component=NettyHttpClient correlationId={} message=http_request url={} method=POST timeoutMs={} headers={} body={}",
                cid,
                sanitizeUrl(url),
                timeout.toMillis(),
                sanitizeHeaders(requestHeaders),
                truncateForLog(body)
        );

        CompletableFuture<HttpResult> future = new CompletableFuture<>();

        SslContext sslContext;
        if (tls) {
            try {
                sslContext = SslContextBuilder.forClient().build();
            } catch (Exception e) {
                CompletableFuture<HttpResult> f = new CompletableFuture<>();
                f.completeExceptionally(e);
                return f;
            }
        } else {
            sslContext = null;
        }

        Bootstrap bootstrap = new Bootstrap();
        bootstrap.group(group)
                .channel(NioSocketChannel.class)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, (int) Math.min(Integer.MAX_VALUE, timeout.toMillis()))
                .handler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel ch) {
                        if (sslContext != null) {
                            SslHandler sslHandler = sslContext.newHandler(ch.alloc(), host, resolvedPort);
                            ch.pipeline().addLast(sslHandler);
                        }
                        ch.pipeline().addLast(new HttpClientCodec());
                        ch.pipeline().addLast(new HttpObjectAggregator(2 * 1024 * 1024));
                        ch.pipeline().addLast(new ReadTimeoutHandler(timeout.toMillis(), TimeUnit.MILLISECONDS));
                        ch.pipeline().addLast(new SimpleChannelInboundHandler<FullHttpResponse>() {
                            @Override
                            protected void channelRead0(ChannelHandlerContext ctx, FullHttpResponse msg) {
                                byte[] bytes = new byte[msg.content().readableBytes()];
                                msg.content().readBytes(bytes);
                                HttpResponseStatus status = msg.status();

                                log.info(
                                        "severity=INFO component=NettyHttpClient correlationId={} message=http_response url={} statusCode={} body={}",
                                        cid,
                                        sanitizeUrl(url),
                                        status.code(),
                                        truncateForLog(bytes)
                                );

                                future.complete(new HttpResult(status.code(), bytes));
                                ctx.close();
                            }

                            @Override
                            public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
                                if (!future.isDone()) {
                                    future.completeExceptionally(cause);
                                }
                                ctx.close();
                            }
                        });
                    }
                });

        bootstrap.connect(host, resolvedPort).addListener((ChannelFutureListener) connectFuture -> {
            if (!connectFuture.isSuccess()) {
                future.completeExceptionally(connectFuture.cause());
                return;
            }
            Channel ch = connectFuture.channel();
            ch.writeAndFlush(req).addListener((ChannelFutureListener) writeFuture -> {
                if (!writeFuture.isSuccess()) {
                    future.completeExceptionally(writeFuture.cause());
                    ch.close();
                }
            });
        });

        future.whenComplete((r, t) -> {
            if (t != null) {
                log.debug("severity=DEBUG component=NettyHttpClient correlationId={} message=netty_request_failed error={}", cid, t.toString());
            }
        });

        return future;
    }

    @Override
    public void close() {
        group.shutdownGracefully();
    }

    public record HttpResult(int statusCode, byte[] body) {
    }

    private static String sanitizeUrl(String rawUrl) {
        if (rawUrl == null) {
            return null;
        }
        String s = rawUrl;
        s = s.replaceAll("([?&]key=)[^&]+", "$1REDACTED");
        s = s.replaceAll("([?&]api_key=)[^&]+", "$1REDACTED");
        return s;
    }

    private static Map<String, String> sanitizeHeaders(Map<String, String> headers) {
        Map<String, String> sanitized = new LinkedHashMap<>();
        if (headers == null) {
            return sanitized;
        }
        for (Map.Entry<String, String> e : headers.entrySet()) {
            String k = e.getKey();
            String v = e.getValue();
            if (k == null) {
                continue;
            }
            String keyLower = k.toLowerCase();
            if ("authorization".equals(keyLower) || "x-api-key".equals(keyLower) || keyLower.contains("api-key")) {
                sanitized.put(k, "REDACTED");
            } else {
                sanitized.put(k, v);
            }
        }
        return sanitized;
    }

    private static String truncateForLog(byte[] bytes) {
        if (bytes == null) {
            return null;
        }
        String s = new String(bytes, StandardCharsets.UTF_8);
        if (s.length() <= LOG_BODY_MAX_CHARS) {
            return s;
        }
        return s.substring(0, LOG_BODY_MAX_CHARS) + "...(truncated)";
    }
}
