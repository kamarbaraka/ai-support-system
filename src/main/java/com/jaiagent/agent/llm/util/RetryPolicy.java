package com.jaiagent.agent.llm.util;

import java.time.Duration;

public final class RetryPolicy {
    private final int maxRetries;
    private final Duration baseBackoff;
    private final Duration maxBackoff;

    public RetryPolicy(int maxRetries, Duration baseBackoff, Duration maxBackoff) {
        if (maxRetries < 0) {
            throw new IllegalArgumentException("maxRetries must be >= 0");
        }
        if (baseBackoff == null || baseBackoff.isNegative()) {
            throw new IllegalArgumentException("baseBackoff must be >= 0");
        }
        if (maxBackoff == null || maxBackoff.isNegative()) {
            throw new IllegalArgumentException("maxBackoff must be >= 0");
        }
        this.maxRetries = maxRetries;
        this.baseBackoff = baseBackoff;
        this.maxBackoff = maxBackoff;
    }

    public int maxRetries() {
        return maxRetries;
    }

    public Duration baseBackoff() {
        return baseBackoff;
    }

    public Duration maxBackoff() {
        return maxBackoff;
    }

    public Duration backoffForAttempt(int attempt) {
        if (attempt <= 0) {
            return Duration.ZERO;
        }
        long multiplier;
        if (attempt >= 62) {
            multiplier = Long.MAX_VALUE;
        } else {
            multiplier = 1L << (attempt - 1);
        }
        Duration candidate = baseBackoff.multipliedBy(multiplier);
        return candidate.compareTo(maxBackoff) > 0 ? maxBackoff : candidate;
    }
}
