package com.goncalorazevedo;

import java.time.Instant;

public record LinkSummary(String slug, String url, Instant creationDate, String createdBy, Instant expiresAt) {
}
