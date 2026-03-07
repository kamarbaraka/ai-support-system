package com.jaiagent.agent.llm.integration;

import com.jaiagent.agent.llm.data.transport.NettyHttpClient;
import com.jaiagent.agent.llm.util.CorrelationId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;
import org.mockserver.client.MockServerClient;
import org.mockserver.model.Header;
import org.mockserver.model.HttpRequest;
import org.mockserver.model.HttpResponse;
import org.testcontainers.containers.MockServerContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
class NettyHttpClientIntegrationTest {

    @Container
    static final MockServerContainer mockServer = new MockServerContainer("mockserver/mockserver:5.15.0");

    @Test
    @Timeout(15)
    @DisabledIfEnvironmentVariable(named = "TESTCONTAINERS_DISABLED", matches = ".*")
    void postJson_sends_correlation_id_header() {
        String correlationId = "test-correlation";

        try (NettyHttpClient client = new NettyHttpClient()) {
            try (MockServerClient ms = new MockServerClient(mockServer.getHost(), mockServer.getServerPort())) {
                ms.when(HttpRequest.request().withMethod("POST").withPath("/test"))
                        .respond(HttpResponse.response()
                                .withStatusCode(200)
                                .withHeader(new Header("Content-Type", "application/json"))
                                .withBody("{\"ok\":true}"));

                String url = "http://" + mockServer.getHost() + ":" + mockServer.getServerPort() + "/test";

                NettyHttpClient.HttpResult result = client.postJson(
                                url,
                                Map.of(),
                                "{}".getBytes(StandardCharsets.UTF_8),
                                Duration.ofSeconds(3),
                                correlationId
                        )
                        .join();

                assertEquals(200, result.statusCode());

                ms.verify(HttpRequest.request()
                        .withMethod("POST")
                        .withPath("/test")
                        .withHeader(CorrelationId.HEADER, correlationId));

                assertTrue(new String(result.body(), StandardCharsets.UTF_8).contains("ok"));
            }
        }
    }
}
