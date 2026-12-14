package com.spring.backend.utils;

public final class AIResponseUtils {
  private AIResponseUtils() {}

  public static String stripMarkdown(String content) {
    if (content == null) return "";
    String result = content.trim();
    if (result.startsWith("```")) {
      int firstNewline = result.indexOf('\n');
      int closingFence = result.lastIndexOf("```");
      if (firstNewline >= 0 && closingFence > firstNewline) {
        return result.substring(firstNewline + 1, closingFence).trim();
      }
    }
    return result;
  }
}
