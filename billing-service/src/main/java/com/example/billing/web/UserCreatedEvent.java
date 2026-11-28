package com.example.billing.web;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;

/** Mirror of the event sent by user-registration. */
public record UserCreatedEvent(@NotNull Long userId, String name, String email, Instant createdAt) {
}
