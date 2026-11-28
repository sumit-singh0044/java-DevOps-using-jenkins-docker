package com.example.user.event;

import java.time.Instant;

/** Published inside user-registration and forwarded to the billing service. */
public record UserCreatedEvent(Long userId, String name, String email, Instant createdAt) {
}
