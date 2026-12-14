package com.spring.backend.configuration;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.retry.autoconfigure.SpringAiRetryProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.retry.RetryListener;
import org.springframework.retry.support.RetryTemplate;

@Configuration
public class ChatClientConfiguration {
  private static final Logger log = LoggerFactory.getLogger(ChatClientConfiguration.class);
  private static final Duration DEFAULT_AI_TIMEOUT = Duration.ofSeconds(6);
  private static final Duration OCR_AI_TIMEOUT = Duration.ofSeconds(20);

  @Bean
  public RetryTemplate retryTemplate(
      SpringAiRetryProperties retryProperties, AiRequestTimeout aiRequestTimeout) {
    var retryTemplate = new RetryTemplate();
    retryTemplate.setRetryPolicy(
        new GeminiRetryPolicy(retryProperties.getMaxAttempts(), aiRequestTimeout));
    retryTemplate.setBackOffPolicy(
        new DeadlineBoundedExponentialBackOffPolicy(
            retryProperties.getBackoff().getInitialInterval().toMillis(),
            retryProperties.getBackoff().getMultiplier(),
            retryProperties.getBackoff().getMaxInterval().toMillis(),
            aiRequestTimeout));
    retryTemplate.registerListener(
        new RetryListener() {
          @Override
          public <T, E extends Throwable> void onError(
              org.springframework.retry.RetryContext context,
              org.springframework.retry.RetryCallback<T, E> callback,
              Throwable throwable) {
            log.warn("Gemini retry {} failed: {}", context.getRetryCount(), throwable.getMessage());
          }
        });
    return retryTemplate;
  }

  @Bean
  public RestClientCustomizer aiHttpClientCustomizer(
      @Value("${spring.ai.openai.base-url}") String baseUrl,
      @Value("${spring.ai.openai.chat.completions-path}") String completionsPath,
      AiRequestTimeout aiRequestTimeout) {
    HttpClient httpClient =
        HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    HttpClient aiHttpClient =
        HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(DEFAULT_AI_TIMEOUT)
            .build();
    HttpClient ocrHttpClient =
        HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(OCR_AI_TIMEOUT)
            .build();
    JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
    factory.setReadTimeout(Duration.ofSeconds(30));
    JdkClientHttpRequestFactory aiFactory = new JdkClientHttpRequestFactory(aiHttpClient);
    aiFactory.setReadTimeout(DEFAULT_AI_TIMEOUT);
    URI completionsUri = URI.create(baseUrl.replaceAll("/+$", "") + completionsPath);
    return builder ->
        builder.requestFactory(
            (uri, method) ->
                createRequest(
                    uri,
                    method,
                    completionsUri,
                    factory,
                    aiFactory,
                    ocrHttpClient,
                    aiRequestTimeout));
  }

  private org.springframework.http.client.ClientHttpRequest createRequest(
      URI uri,
      org.springframework.http.HttpMethod method,
      URI completionsUri,
      JdkClientHttpRequestFactory factory,
      JdkClientHttpRequestFactory aiFactory,
      HttpClient ocrHttpClient,
      AiRequestTimeout aiRequestTimeout)
      throws IOException {
    if (!completionsUri.equals(uri)) {
      return factory.createRequest(uri, method);
    }
    if (!aiRequestTimeout.isOcrRequest()) {
      return aiFactory.createRequest(uri, method);
    }

    JdkClientHttpRequestFactory ocrFactory = new JdkClientHttpRequestFactory(ocrHttpClient);
    ocrFactory.setReadTimeout(aiRequestTimeout.remainingOcrTimeout(OCR_AI_TIMEOUT));
    return ocrFactory.createRequest(uri, method);
  }

  @Bean
  public ChatClient chatClient(ChatModel chatModel) {
    return ChatClient.builder(chatModel).build();
  }
}
