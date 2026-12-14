package com.spring.backend.configuration;

import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;

@Component
public class AiRequestTimeout {
  private final ThreadLocal<Long> ocrDeadlineNanos = new ThreadLocal<>();
  private final ExecutorService ocrExecutor = Executors.newVirtualThreadPerTaskExecutor();
  private final Duration ocrTotalTimeout;

  @Autowired
  public AiRequestTimeout(@Value("${app.ai.ocr.total-timeout:45s}") Duration ocrTotalTimeout) {
    this.ocrTotalTimeout = ocrTotalTimeout;
  }

  public AiRequestTimeout() {
    this(Duration.ofSeconds(30));
  }

  public boolean isOcrRequest() {
    return ocrDeadlineNanos.get() != null;
  }

  public Duration getOcrTotalTimeout() {
    return ocrTotalTimeout;
  }

  public Duration remainingOcrTimeout(Duration maximumTimeout) {
    Long deadline = ocrDeadlineNanos.get();
    if (deadline == null) {
      return maximumTimeout;
    }

    long remainingNanos = Math.max(0, deadline - System.nanoTime());
    long maximumNanos = maximumTimeout.toNanos();
    return Duration.ofNanos(Math.max(1_000_000, Math.min(remainingNanos, maximumNanos)));
  }

  public long remainingOcrNanos() {
    Long deadline = ocrDeadlineNanos.get();
    return deadline == null ? Long.MAX_VALUE : Math.max(0, deadline - System.nanoTime());
  }

  public <T> T withOcrRequest(Supplier<T> operation) {
    Long previousDeadline = ocrDeadlineNanos.get();
    long deadline =
        previousDeadline == null ? System.nanoTime() + ocrTotalTimeout.toNanos() : previousDeadline;
    long remainingNanos = deadline - System.nanoTime();
    if (remainingNanos <= 0) {
      throw new ResourceAccessException("OCR request exceeded its total time limit");
    }

    Future<T> operationFuture =
        ocrExecutor.submit(
            () -> {
              Long workerPreviousDeadline = ocrDeadlineNanos.get();
              ocrDeadlineNanos.set(deadline);
              try {
                return operation.get();
              } finally {
                if (workerPreviousDeadline == null) {
                  ocrDeadlineNanos.remove();
                } else {
                  ocrDeadlineNanos.set(workerPreviousDeadline);
                }
              }
            });
    try {
      return operationFuture.get(remainingNanos, TimeUnit.NANOSECONDS);
    } catch (InterruptedException exception) {
      operationFuture.cancel(true);
      Thread.currentThread().interrupt();
      throw new ResourceAccessException("OCR request was interrupted", new IOException(exception));
    } catch (TimeoutException exception) {
      operationFuture.cancel(true);
      throw new ResourceAccessException(
          "OCR request exceeded its total time limit", new IOException(exception));
    } catch (ExecutionException exception) {
      Throwable cause = exception.getCause();
      if (cause instanceof RuntimeException runtimeException) {
        throw runtimeException;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw new IllegalStateException("OCR request failed", cause);
    }
  }

  @PreDestroy
  public void shutdownOcrExecutor() {
    ocrExecutor.shutdownNow();
  }
}
