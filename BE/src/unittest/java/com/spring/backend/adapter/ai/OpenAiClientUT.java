package com.spring.backend.adapter.ai;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.spring.backend.adapter.s3.S3Adapter;
import com.spring.backend.configuration.AiRequestTimeout;
import com.spring.backend.configuration.ChatClientConfiguration;
import com.spring.backend.controller.GlobalExceptionHandler;
import com.spring.backend.exception.AIServiceException;
import com.spring.backend.utils.AIResponseUtils;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import org.junit.jupiter.api.*;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.retry.autoconfigure.SpringAiRetryProperties;
import org.springframework.retry.support.RetryTemplate;

class OpenAiClientUT {
  private WireMockServer server;
  private OpenAiClient client;
  private S3Adapter s3Adapter;
  private AiRequestTimeout aiRequestTimeout;

  @BeforeEach
  void setUp() {
    server = new WireMockServer(wireMockConfig().dynamicPort());
    server.start();
    aiRequestTimeout = new AiRequestTimeout();
    s3Adapter = mock(S3Adapter.class);
    client = createClient(aiRequestTimeout, RetryTemplate.builder().maxAttempts(1).build());
  }

  @AfterEach
  void tearDown() {
    server.stop();
  }

  private void reply(String content) throws Exception {
    String response = response(content);
    server.stubFor(
        post(urlEqualTo("/v1beta/openai/chat/completions")).willReturn(okJson(response)));
  }

  private String response(String content) throws Exception {
    return new com.fasterxml.jackson.databind.ObjectMapper()
        .writeValueAsString(
            java.util.Map.of(
                "id",
                "test",
                "object",
                "chat.completion",
                "created",
                1,
                "model",
                "gemini-2.5-flash",
                "choices",
                java.util.List.of(
                    java.util.Map.of(
                        "index",
                        0,
                        "message",
                        java.util.Map.of("role", "assistant", "content", content),
                        "finish_reason",
                        "stop"))));
  }

  private OpenAiClient createClient(AiRequestTimeout timeout, RetryTemplate retryTemplate) {
    var restClientBuilder = org.springframework.web.client.RestClient.builder();
    new ChatClientConfiguration()
        .aiHttpClientCustomizer(server.baseUrl() + "/v1beta/openai", "/chat/completions", timeout)
        .customize(restClientBuilder);
    OpenAiApi api =
        OpenAiApi.builder()
            .apiKey("test-key")
            .restClientBuilder(restClientBuilder)
            .baseUrl(server.baseUrl() + "/v1beta/openai")
            .completionsPath("/chat/completions")
            .build();
    OpenAiChatModel model =
        OpenAiChatModel.builder()
            .openAiApi(api)
            .retryTemplate(retryTemplate)
            .defaultOptions(OpenAiChatOptions.builder().model("gemini-2.5-flash").build())
            .build();
    return new OpenAiClient(ChatClient.builder(model).build(), s3Adapter, timeout, "test-key");
  }

  private RetryTemplate retryTemplate(AiRequestTimeout timeout, int maxAttempts) {
    var properties = new SpringAiRetryProperties();
    properties.setMaxAttempts(maxAttempts);
    properties.getBackoff().setInitialInterval(Duration.ofMillis(40));
    properties.getBackoff().setMultiplier(2);
    properties.getBackoff().setMaxInterval(Duration.ofMillis(80));
    return new ChatClientConfiguration().retryTemplate(properties, timeout);
  }

  @Test
  void sendsChatToGeminiCompatibleEndpoint() throws Exception {
    reply("Xin chao");
    assertThat(client.chat("Assistant", "Hello")).isEqualTo("Xin chao");
    server.verify(
        postRequestedFor(urlEqualTo("/v1beta/openai/chat/completions"))
            .withHeader("Authorization", equalTo("Bearer test-key"))
            .withRequestBody(containing("must be in Vietnamese"))
            .withRequestBody(matchingJsonPath("$.model", equalTo("gemini-2.5-flash"))));
  }

  @Test
  void classifiesMarkdownWrappedJson() throws Exception {
    reply("```json\n{\"intent\":\"ORDER\",\"confidence\":0.9}\n```");
    assertThat(client.classify("Dat hang")).isEqualTo("ORDER");
  }

  @Test
  void malformedClassificationFallsBack() throws Exception {
    reply("not json");
    assertThat(client.classify("Hello")).isEqualTo("OTHER");
  }

  @Test
  void missingConfidenceDoesNotDiscardIntent() throws Exception {
    reply("{\"intent\":\"PROFILE\"}");
    assertThat(client.classify("Ho so")).isEqualTo("PROFILE");
  }

  @Test
  void missingKeyDoesNotSendRequest() {
    OpenAiClient unconfigured =
        new OpenAiClient(
            mock(ChatClient.class),
            mock(S3Adapter.class),
            new AiRequestTimeout(),
            "not-configured");
    assertThatThrownBy(() -> unconfigured.chat("Assistant", "Hello"))
        .isInstanceOf(AIServiceException.class)
        .hasMessageContaining("GEMINI_API_KEY");
    server.verify(0, postRequestedFor(anyUrl()));
  }

  @Test
  void timesOutBeforeGeminiReturnsItsDelayedResponse() {
    server.stubFor(
        post(urlEqualTo("/v1beta/openai/chat/completions"))
            .willReturn(aResponse().withStatus(503).withFixedDelay(15_000)));

    assertThatThrownBy(() -> client.chat("Assistant", "Hello"))
        .isInstanceOf(AIServiceException.class)
        .hasRootCauseInstanceOf(HttpTimeoutException.class);
  }

  @Test
  void imageRequestCanWaitLongerThanTheDefaultAiTimeout() {
    when(s3Adapter.getUrl("card.png")).thenReturn(server.baseUrl() + "/card.png");
    server.stubFor(
        get(urlEqualTo("/card.png"))
            .willReturn(ok().withHeader("Content-Type", "image/png").withBody(new byte[] {1})));
    server.stubFor(
        post(urlEqualTo("/v1beta/openai/chat/completions"))
            .willReturn(aResponse().withStatus(503).withFixedDelay(8_000)));
    long startedAt = System.nanoTime();

    assertThatThrownBy(() -> client.chat("Read identity number", "Tra cứu", "card.png"))
        .isInstanceOf(AIServiceException.class);

    long elapsedMillis =
        java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
    assertThat(elapsedMillis).isBetween(7_000L, 19_000L);
    assertThat(aiRequestTimeout.isOcrRequest()).isFalse();
  }

  @Test
  void imageRequestRetries503WithJitteredExponentialBackoff() throws Exception {
    aiRequestTimeout = new AiRequestTimeout(Duration.ofSeconds(2));
    client = createClient(aiRequestTimeout, retryTemplate(aiRequestTimeout, 3));
    when(s3Adapter.getUrl("card.png")).thenReturn(server.baseUrl() + "/card.png");
    server.stubFor(
        get(urlEqualTo("/card.png"))
            .willReturn(ok().withHeader("Content-Type", "image/png").withBody(new byte[] {1})));
    server.stubFor(
        post(urlEqualTo("/v1beta/openai/chat/completions"))
            .inScenario("Gemini transient 503")
            .whenScenarioStateIs(com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED)
            .willSetStateTo("second attempt")
            .willReturn(aResponse().withStatus(503).withBody("temporarily unavailable")));
    server.stubFor(
        post(urlEqualTo("/v1beta/openai/chat/completions"))
            .inScenario("Gemini transient 503")
            .whenScenarioStateIs("second attempt")
            .willSetStateTo("third attempt")
            .willReturn(aResponse().withStatus(503).withBody("temporarily unavailable")));
    server.stubFor(
        post(urlEqualTo("/v1beta/openai/chat/completions"))
            .inScenario("Gemini transient 503")
            .whenScenarioStateIs("third attempt")
            .willReturn(okJson(response("Đã đọc ảnh"))));
    long startedAt = System.nanoTime();

    assertThat(client.chat("Read identity card", "Đọc CCCD", "card.png")).isEqualTo("Đã đọc ảnh");

    long elapsedMillis =
        java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
    assertThat(elapsedMillis).isBetween(100L, 1_500L);
    server.verify(3, postRequestedFor(urlEqualTo("/v1beta/openai/chat/completions")));
    assertThat(aiRequestTimeout.isOcrRequest()).isFalse();
  }

  @Test
  void imageRequestStopsRetryingAtItsTotalDeadline() {
    aiRequestTimeout = new AiRequestTimeout(Duration.ofMillis(500));
    client = createClient(aiRequestTimeout, retryTemplate(aiRequestTimeout, 3));
    when(s3Adapter.getUrl("card.png")).thenReturn(server.baseUrl() + "/card.png");
    server.stubFor(
        get(urlEqualTo("/card.png"))
            .willReturn(ok().withHeader("Content-Type", "image/png").withBody(new byte[] {1})));
    server.stubFor(
        post(urlEqualTo("/v1beta/openai/chat/completions"))
            .willReturn(aResponse().withStatus(503).withFixedDelay(3_000)));
    long startedAt = System.nanoTime();

    assertThatThrownBy(() -> client.chat("Read identity card", "Đọc CCCD", "card.png"))
        .isInstanceOf(AIServiceException.class)
        .hasCauseInstanceOf(org.springframework.web.client.ResourceAccessException.class);

    server.verify(1, postRequestedFor(urlEqualTo("/v1beta/openai/chat/completions")));
    long elapsedMillis =
        java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
    assertThat(elapsedMillis).isBetween(400L, 1_500L);
    assertThat(aiRequestTimeout.isOcrRequest()).isFalse();
  }

  @Test
  void retryTemplateDeadlineStopsStartingMoreAttempts() {
    aiRequestTimeout = new AiRequestTimeout(Duration.ofMillis(500));
    RetryTemplate retryTemplate = retryTemplate(aiRequestTimeout, 3);
    var attempts = new java.util.concurrent.atomic.AtomicInteger();

    assertThatThrownBy(
            () ->
                aiRequestTimeout.withOcrRequest(
                    () ->
                        retryTemplate.execute(
                            context -> {
                              attempts.incrementAndGet();
                              try {
                                Thread.sleep(600);
                              } catch (InterruptedException exception) {
                                Thread.currentThread().interrupt();
                              }
                              throw new org.springframework.web.client.ResourceAccessException(
                                  "simulated timeout");
                            })))
        .isInstanceOf(org.springframework.web.client.ResourceAccessException.class);

    assertThat(attempts).hasValue(1);
  }

  @Test
  void providerErrorsKeepCauseAndReturnSafeResponse() {
    server.stubFor(
        post(anyUrl()).willReturn(aResponse().withStatus(401).withBody("private-provider-detail")));
    AIServiceException failure =
        catchThrowableOfType(() -> client.chat("Assistant", "Hello"), AIServiceException.class);
    assertThat(failure).hasCauseInstanceOf(RuntimeException.class);
    var response = new GlobalExceptionHandler().handleAIServiceException(failure);
    assertThat(response.getStatusCode().value()).isEqualTo(503);
    assertThat(response.getBody().getError().getCode()).isEqualTo("AI_UNAVAILABLE");
    assertThat(response.getBody().getError().getMessage())
        .doesNotContain("private-provider-detail");
  }

  @Test
  void stripsOnlyOuterMarkdownFence() {
    assertThat(AIResponseUtils.stripMarkdown("  ```json\n{\"status\":\"COMPLETE\"}\n```  "))
        .isEqualTo("{\"status\":\"COMPLETE\"}");
    assertThat(AIResponseUtils.stripMarkdown(null)).isEmpty();
  }

  @Test
  void mapsProvider429WithoutReturningProviderDetails() {
    server.stubFor(
        post(anyUrl())
            .willReturn(
                aResponse()
                    .withStatus(429)
                    .withHeader("Content-Type", "application/json")
                    .withBody("{\"error\":{\"code\":429,\"status\":\"RESOURCE_EXHAUSTED\"}}")));
    assertThatThrownBy(() -> client.chat("Assistant", "Hello"))
        .isInstanceOf(com.spring.backend.exception.AIRateLimitException.class);
  }

  @Test
  void imageRequestPreservesProviderQuotaError() {
    when(s3Adapter.getUrl("card.png")).thenReturn(server.baseUrl() + "/card.png");
    server.stubFor(
        get(urlEqualTo("/card.png"))
            .willReturn(
                ok().withHeader("Content-Type", "image/png").withBody(new byte[] {1, 2, 3})));
    server.stubFor(
        post(anyUrl())
            .willReturn(
                aResponse()
                    .withStatus(429)
                    .withHeader("Content-Type", "application/json")
                    .withBody("{\"error\":{\"code\":429,\"status\":\"RESOURCE_EXHAUSTED\"}}")));
    assertThatThrownBy(() -> client.chat("Read identity number", "Tra cứu", "card.png"))
        .isInstanceOf(com.spring.backend.exception.AIRateLimitException.class);
  }
}
