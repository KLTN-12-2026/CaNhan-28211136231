package com.spring.backend.adapter.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.spring.backend.adapter.s3.S3Adapter;
import com.spring.backend.configuration.AiRequestTimeout;
import com.spring.backend.exception.AIServiceException;
import com.spring.backend.service.AIClient;
import com.spring.backend.utils.AIResponseUtils;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.net.URLConnection;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeType;
import org.springframework.util.MimeTypeUtils;

@Service
@Slf4j
public class OpenAiClient implements AIClient {

  private static final int OCR_IMAGE_TIMEOUT_MILLIS = 20_000;

  private static final String RESPONSE_LANGUAGE =
      """

      All user-facing replies, questions, confirmations and error messages must be in Vietnamese,
      including the message field inside JSON responses. Keep JSON keys, intent names, status codes,
      field names and extracted user data unchanged. For classification tasks, return only the
      requested technical code or JSON without translating codes or adding explanations.
      """;

  private final ChatClient chatClient;
  private final S3Adapter s3Adapter;
  private final AiRequestTimeout aiRequestTimeout;
  private final String apiKey;
  private final String primaryModel;
  private final String ocrFallbackModel;

  public OpenAiClient(
      ChatClient chatClient,
      S3Adapter s3Adapter,
      AiRequestTimeout aiRequestTimeout,
      @Value("${spring.ai.openai.api-key}") String apiKey,
      @Value("${spring.ai.openai.chat.options.model}") String primaryModel,
      @Value("${app.ai.ocr.fallback-model:gemini-3.6-flash}") String ocrFallbackModel) {
    this.chatClient = chatClient;
    this.s3Adapter = s3Adapter;
    this.aiRequestTimeout = aiRequestTimeout;
    this.apiKey = apiKey;
    this.primaryModel = primaryModel;
    this.ocrFallbackModel = ocrFallbackModel;
  }

  private void requireApiKey() {
    if (apiKey == null || apiKey.isBlank() || "not-configured".equals(apiKey)) {
      throw new AIServiceException("GEMINI_API_KEY is not configured", null);
    }
  }

  // ── CLASSIFY ─────────────────────────────────────────────────────────

  @Override
  public String classify(String message) {
    String systemPrompt =
        """
                Classify the user intent. Return JSON only, no explanation, no markdown.
                Intents: CREATE_ACCOUNT | PROFILE | ORDER | OCR_IDENTITY | LIQUIDATE_PRODUCT | SEARCH_LIQUIDATION | OTHER
                SEARCH_LIQUIDATION: search, browse or look up products currently listed for liquidation.
                OCR_IDENTITY: look up an existing customer from a CCCD / identity card image.
                LIQUIDATE_PRODUCT: publish or list an existing product for liquidation / clearance sale.
                CREATE_ACCOUNT: create a new account, not look up an existing customer.
                Format: {"intent":"<INTENT>","confidence":<0.0-1.0>}
                """;

    String raw = call(systemPrompt, message);

    try {
      JsonNode node = new ObjectMapper().readTree(AIResponseUtils.stripMarkdown(raw));
      String intent = node.path("intent").asText("OTHER");
      double confidence = node.path("confidence").asDouble(0);
      log.debug("Classified intent={} confidence={}", intent, confidence);
      return intent;
    } catch (Exception e) {
      log.warn("Failed to parse AI intent classification");
      return "OTHER";
    }
  }

  // ── CHAT ─────────────────────────────────────────────────────────────

  @Override
  public String chat(String systemPrompt, String message) {
    return call(systemPrompt, message);
  }

  @Override
  public String chat(String systemPrompt, String message, String fileUrl) {
    requireApiKey();
    try {
      URL imageUrl = URI.create(s3Adapter.getUrl(fileUrl)).toURL();
      URLConnection connection = imageUrl.openConnection();
      connection.setConnectTimeout(OCR_IMAGE_TIMEOUT_MILLIS);
      connection.setReadTimeout(OCR_IMAGE_TIMEOUT_MILLIS);
      byte[] imageBytes;
      try (InputStream stream = connection.getInputStream()) {
        imageBytes = stream.readAllBytes();
      }
      String contentType = connection.getContentType();
      MimeType mimeType =
          contentType != null && contentType.startsWith("image/")
              ? MimeTypeUtils.parseMimeType(contentType)
              : MimeTypeUtils.IMAGE_JPEG;
      Resource imageResource = new ByteArrayResource(imageBytes);
      return aiRequestTimeout.withOcrRequest(
          () -> {
            try {
              return callWithImage(systemPrompt, message, mimeType, imageResource, primaryModel);
            } catch (RuntimeException primaryFailure) {
              if (!AIProviderErrors.hasHttpStatus(primaryFailure, 503)
                  || ocrFallbackModel == null
                  || ocrFallbackModel.isBlank()
                  || ocrFallbackModel.equals(primaryModel)) {
                throw primaryFailure;
              }
              log.warn(
                  "Primary Gemini OCR model {} returned HTTP 503; trying fallback model {}",
                  primaryModel,
                  ocrFallbackModel);
              return callWithImage(
                  systemPrompt, message, mimeType, imageResource, ocrFallbackModel);
            }
          });
    } catch (IOException | RuntimeException e) {
      throw AIProviderErrors.wrap("AI image request failed", e);
    }
  }

  // ── INTERNAL ─────────────────────────────────────────────────────────

  private String call(String systemPrompt, String userMessage) {
    requireApiKey();
    try {
      return requireContent(
          chatClient
              .prompt()
              .system(systemPrompt + RESPONSE_LANGUAGE)
              .user(userMessage)
              .call()
              .content());
    } catch (RuntimeException e) {
      throw AIProviderErrors.wrap("AI provider request failed", e);
    }
  }

  private String callWithImage(
      String systemPrompt,
      String message,
      MimeType mimeType,
      Resource imageResource,
      String model) {
    return requireContent(
        chatClient
            .prompt()
            .system(systemPrompt + RESPONSE_LANGUAGE)
            .user(u -> u.text(message).media(mimeType, imageResource))
            .options(OpenAiChatOptions.builder().model(model).build())
            .call()
            .content());
  }

  private String requireContent(String content) {
    if (content == null || content.isBlank()) {
      throw new AIServiceException("AI provider returned an empty response", null);
    }
    return content;
  }
}
