package com.jaiagent.agent.llm.util;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

public final class AsyncRetry {
    private final RetryPolicy policy;
    private final ScheduledExecutorService scheduler;

    public AsyncRetry(RetryPolicy policy, ScheduledExecutorService scheduler) {
        this.policy = Objects.requireNonNull(policy, "policy");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    public <T> CompletableFuture<T> execute(Supplier<CompletableFuture<T>> action, ShouldRetry<T> shouldRetry) {
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(shouldRetry, "shouldRetry");
        CompletableFuture<T> result = new CompletableFuture<>();
        attempt(action, shouldRetry, result, 0);
        return result;
    }

    private <T> void attempt(
            Supplier<CompletableFuture<T>> action,
            ShouldRetry<T> shouldRetry,
            CompletableFuture<T> result,
            int attempt
    ) {
        action.get().whenComplete((value, throwable) -> {
            if (throwable == null && !shouldRetry.shouldRetry(value, null)) {
                result.complete(value);
                return;
            }
            if (throwable != null && !shouldRetry.shouldRetry(null, throwable)) {
                result.completeExceptionally(throwable);
                return;
            }

            if (attempt >= policy.maxRetries()) {
                if (throwable != null) {
                    result.completeExceptionally(throwable);
                } else {
                    result.complete(value);
                }
                return;
            }

            Duration delay = policy.backoffForAttempt(attempt + 1);
            scheduler.schedule(
                    () -> attempt(action, shouldRetry, result, attempt + 1),
                    delay.toMillis(),
                    TimeUnit.MILLISECONDS
            );
        });
    }

    @FunctionalInterface
    public interface ShouldRetry<T> {
        boolean shouldRetry(T value, Throwable error);
    }
}
