package com.example.spamer.dispatch.domain;

/** Итог отправки одного сообщения на приёмник. */
public record Delivery(int httpStatus, boolean ok, String responseSnippet, long latencyMs) {
}
