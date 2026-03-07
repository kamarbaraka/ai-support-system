package com.jaiagent.agent.llm.unit;

import com.jaiagent.agent.llm.util.RetryPolicy;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RetryPolicyTest {

    @Test
    void backoff_is_exponential_and_capped() {
        RetryPolicy policy = new RetryPolicy(3, Duration.ofMillis(100), Duration.ofMillis(250));

        assertEquals(Duration.ZERO, policy.backoffForAttempt(0));
        assertEquals(Duration.ofMillis(100), policy.backoffForAttempt(1));
        assertEquals(Duration.ofMillis(200), policy.backoffForAttempt(2));
        assertEquals(Duration.ofMillis(250), policy.backoffForAttempt(3));
        assertEquals(Duration.ofMillis(250), policy.backoffForAttempt(4));
    }

    @Test
    void invalid_policy_throws() {
        assertThrows(IllegalArgumentException.class, () -> new RetryPolicy(-1, Duration.ZERO, Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new RetryPolicy(1, null, Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new RetryPolicy(1, Duration.ofMillis(-1), Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new RetryPolicy(1, Duration.ZERO, null));
        assertThrows(IllegalArgumentException.class, () -> new RetryPolicy(1, Duration.ZERO, Duration.ofMillis(-1)));
    }
}
