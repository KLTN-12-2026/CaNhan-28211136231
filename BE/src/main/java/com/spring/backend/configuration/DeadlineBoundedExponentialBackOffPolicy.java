package com.spring.backend.configuration;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import org.springframework.retry.RetryContext;
import org.springframework.retry.backoff.BackOffContext;
import org.springframework.retry.backoff.BackOffInterruptedException;
import org.springframework.retry.backoff.BackOffPolicy;

public class DeadlineBoundedExponentialBackOffPolicy implements BackOffPolicy {
  private final long initialIntervalMillis;
  private final double multiplier;
  private final long maximumIntervalMillis;
  private final AiRequestTimeout aiRequestTimeout;

  public DeadlineBoundedExponentialBackOffPolicy(
      long initialIntervalMillis,
      double multiplier,
      long maximumIntervalMillis,
      AiRequestTimeout aiRequestTimeout) {
    this.initialIntervalMillis = initialIntervalMillis;
    this.multiplier = multiplier;
    this.maximumIntervalMillis = maximumIntervalMillis;
    this.aiRequestTimeout = aiRequestTimeout;
  }

  @Override
  public BackOffContext start(RetryContext context) {
    return new ExponentialBackOffContext(initialIntervalMillis);
  }

  @Override
  public void backOff(BackOffContext context) throws BackOffInterruptedException {
    ExponentialBackOffContext backOffContext = (ExponentialBackOffContext) context;
    long intervalMillis = Math.min(backOffContext.nextIntervalMillis, maximumIntervalMillis);
    long remainingNanos = aiRequestTimeout.remainingOcrNanos();
    long intervalNanos = TimeUnit.MILLISECONDS.toNanos(intervalMillis);
    if (remainingNanos != Long.MAX_VALUE) {
      intervalNanos = Math.min(intervalNanos, remainingNanos);
    }

    long minimumJitterNanos =
        Math.min(TimeUnit.MILLISECONDS.toNanos(intervalMillis / 2), intervalNanos);
    long delayNanos =
        intervalNanos <= minimumJitterNanos
            ? intervalNanos
            : ThreadLocalRandom.current().nextLong(minimumJitterNanos, intervalNanos + 1);
    try {
      TimeUnit.NANOSECONDS.sleep(delayNanos);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new BackOffInterruptedException("Interrupted during Gemini retry backoff", exception);
    }

    backOffContext.nextIntervalMillis =
        Math.min(
            maximumIntervalMillis,
            Math.max(intervalMillis + 1, Math.round(intervalMillis * multiplier)));
  }

  private static final class ExponentialBackOffContext implements BackOffContext {
    private long nextIntervalMillis;

    private ExponentialBackOffContext(long initialIntervalMillis) {
      this.nextIntervalMillis = initialIntervalMillis;
    }
  }
}
