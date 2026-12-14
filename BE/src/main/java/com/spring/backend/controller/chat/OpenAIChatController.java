package com.spring.backend.controller.chat;

import com.spring.backend.dto.chat.ChatHistoryItemDto;
import com.spring.backend.dto.chat.ChatRequestDto;
import com.spring.backend.dto.chat.ChatResponseDto;
import com.spring.backend.helper.UserHelper;
import com.spring.backend.service.AgentService;
import com.spring.backend.service.ChatHistoryService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class OpenAIChatController {

  private final AgentService agentService;
  private final ChatHistoryService chatHistoryService;
  private final UserHelper userHelper;
  private final com.spring.backend.service.chat.RegistrationImageService registrationImages;

  @PostMapping
  public ChatResponseDto sendMessage(
      @RequestBody ChatRequestDto chatRequestDto, HttpServletRequest request) {
    String session = currentSessionId(request);
    if (session.startsWith("guest:")
        && chatRequestDto.getFileUrl() != null
        && !chatRequestDto.getFileUrl().isBlank()) {
      registrationImages.requireOwned(session, chatRequestDto.getFileUrl());
    }
    return agentService.process(session, chatRequestDto.getContent(), chatRequestDto.getFileUrl());
  }

  @PostMapping(
      value = "/identity-image",
      consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
  public com.spring.backend.dto.image.ImageResponseDto uploadIdentityImage(
      @RequestPart("file") org.springframework.web.multipart.MultipartFile file,
      HttpServletRequest request) {
    return registrationImages.upload(currentSessionId(request), file);
  }

  @GetMapping("/history")
  public List<ChatHistoryItemDto> getHistory(HttpServletRequest request) {
    return chatHistoryService.getHistory(currentSessionId(request));
  }

  private String currentSessionId(HttpServletRequest request) {
    Long userId = userHelper.getCurrentUserId();
    if (userId == null) {
      String guestId = request.getHeader("X-Chat-Session");
      if (guestId != null
          && guestId.matches(
              "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")) {
        return "guest:" + guestId;
      }
      return "guest:" + request.getSession(true).getId();
    }
    return userId.toString();
  }
}
