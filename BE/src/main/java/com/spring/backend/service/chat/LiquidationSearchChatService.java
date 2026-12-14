package com.spring.backend.service.chat;

import com.spring.backend.dto.chat.ChatResponseDto;
import com.spring.backend.dto.classifier.AgentContext;
import com.spring.backend.entity.ProductEntity;
import com.spring.backend.enums.AgentAIStep;
import com.spring.backend.enums.ProductStatus;
import com.spring.backend.repository.ProductRepository;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LiquidationSearchChatService extends AbstractChatService {
  private final ProductRepository productRepository;

  public record Item(Long id, String name, String code, double price, int availableQty) {}

  public record Result(List<Item> products, boolean hasMore) {}

  @Override
  @Transactional(readOnly = true)
  public ChatResponseDto<Result> process(AgentContext ctx, String message, String fileUrl) {
    int separator = message.indexOf(':');
    String query =
        separator >= 0
            ? message.substring(separator + 1).trim()
            : message
                .replaceAll(
                    "(?iu)(tra cứu|tra cuu|danh sách|danh sach|sản phẩm|san pham|thanh lý|thanh ly|đang|dang|cho tôi|cho toi|tìm|tim|xem|các|cac)",
                    " ")
                .trim()
                .replaceAll("\\s+", " ");
    Specification<ProductEntity> spec =
        (root, criteria, cb) -> {
          var predicate =
              cb.and(
                  cb.isTrue(root.get("isActived")),
                  cb.equal(root.get("status"), ProductStatus.LIQUIDATION),
                  cb.greaterThan(root.get("availableQty"), 0));
          if (query.isBlank()) return predicate;
          String pattern =
              "%"
                  + query
                      .toLowerCase(Locale.ROOT)
                      .replace("\\", "\\\\")
                      .replace("%", "\\%")
                      .replace("_", "\\_")
                  + "%";
          return cb.and(
              predicate,
              cb.or(
                  cb.like(cb.lower(root.get("name")), pattern, '\\'),
                  cb.like(cb.lower(root.get("code")), pattern, '\\')));
        };
    var page =
        productRepository.findAll(spec, PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "id")));
    List<Item> items =
        page.getContent().stream()
            .map(
                p ->
                    new Item(
                        p.getId(), p.getName(), p.getCode(), p.getPrice(), p.getAvailableQty()))
            .toList();
    String reply =
        items.isEmpty()
            ? "Không tìm thấy sản phẩm đang thanh lý còn hàng phù hợp."
            : "Sản phẩm đang thanh lý:\n"
                + String.join(
                    "\n",
                    items.stream()
                        .map(
                            p ->
                                "• "
                                    + p.name()
                                    + " (ID: "
                                    + p.id()
                                    + ", mã: "
                                    + p.code()
                                    + "), giá: "
                                    + java.math.BigDecimal.valueOf(p.price()).toPlainString()
                                    + " VNĐ, còn "
                                    + p.availableQty()
                                    + ".")
                        .toList())
                + (page.hasNext()
                    ? "\nCòn sản phẩm khác. Hãy thêm tên hoặc mã để thu hẹp kết quả."
                    : "");
    ctx.setStep(AgentAIStep.COMPLETED);
    return ChatResponseDto.<Result>builder()
        .status("success")
        .data(
            ChatResponseDto.ChatData.<Result>builder()
                .reply(reply)
                .intent(intent().name())
                .isComplete(true)
                .result(new Result(items, page.hasNext()))
                .messages(ctx.getMessages())
                .build())
        .build();
  }

  @Override
  public AIIntent intent() {
    return AIIntent.SEARCH_LIQUIDATION;
  }
}
