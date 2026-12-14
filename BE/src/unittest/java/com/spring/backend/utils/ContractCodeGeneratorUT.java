package com.spring.backend.utils;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ContractCodeGeneratorUT {

  @Test
  @DisplayName("generate() returns code with P- prefix and 12 digits")
  void generate_HasExpectedFormat() {
    String code = ContractCodeGenerator.generate();

    assertThat(code).isNotNull();
    assertThat(code).startsWith("P-");
    assertThat(code).matches("P-\\d{12}");
  }

  @Test
  @DisplayName("generate() produces distinct codes")
  void generate_ProducesDistinctCodes() {
    java.util.Set<String> codes = new java.util.HashSet<>();

    for (int i = 0; i < 200; i++) {
      codes.add(ContractCodeGenerator.generate());
    }

    // Ngày (6 số) + 6 số ngẫu nhiên => xác suất trùng rất thấp
    assertThat(codes).hasSizeGreaterThan(195);
  }

  @Test
  @DisplayName("generate() embeds the current date")
  void generate_EmbedsCurrentDate() {
    String expectedDate =
        java.time.LocalDateTime.now()
            .format(java.time.format.DateTimeFormatter.ofPattern("yyMMdd"));

    assertThat(ContractCodeGenerator.generate()).startsWith("P-" + expectedDate);
  }
}
