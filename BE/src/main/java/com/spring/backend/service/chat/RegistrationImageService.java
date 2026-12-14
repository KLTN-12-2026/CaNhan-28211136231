package com.spring.backend.service.chat;

import com.spring.backend.adapter.s3.S3Adapter;
import com.spring.backend.dto.image.ImageResponseDto;
import java.io.IOException;
import java.time.Duration;
import java.util.Set;
import javax.imageio.ImageIO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class RegistrationImageService {
  private final S3Adapter s3Adapter;
  private final StringRedisTemplate redis;

  public ImageResponseDto upload(String session, MultipartFile file) {
    if (file.isEmpty()
        || file.getSize() > 5 * 1024 * 1024
        || !Set.of("image/jpeg", "image/png").contains(String.valueOf(file.getContentType()))) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Chỉ nhận ảnh CCCD JPEG hoặc PNG tối đa 5 MB.");
    }
    try (var input = ImageIO.createImageInputStream(file.getInputStream())) {
      var readers = ImageIO.getImageReaders(input);
      if (!readers.hasNext()) throw new IOException("Invalid image");
      var reader = readers.next();
      try {
        reader.setInput(input);
        String format = reader.getFormatName();
        if ((!format.equalsIgnoreCase("JPEG") && !format.equalsIgnoreCase("PNG"))
            || (long) reader.getWidth(0) * reader.getHeight(0) > 25_000_000L) {
          throw new IOException("Unsupported image");
        }
      } finally {
        reader.dispose();
      }
    } catch (IOException | RuntimeException ex) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Ảnh không hợp lệ. Vui lòng chọn ảnh JPEG hoặc PNG rõ nét.");
    }
    var uploaded = s3Adapter.uploadFile(file);
    redis
        .opsForValue()
        .set("registration:image:" + uploaded.getKey(), session, Duration.ofMinutes(30));
    return ImageResponseDto.builder().url(uploaded.getKey()).build();
  }

  public void requireOwned(String session, String key) {
    if (!session.equals(redis.opsForValue().get("registration:image:" + key))) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Vui lòng tải lại ảnh CCCD trong phiên chat này.");
    }
  }
}
