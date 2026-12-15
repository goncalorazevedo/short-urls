package com.goncalorazevedo;

import java.time.Instant;

public record UrlInfo(String url, Instant creationDate, String createdBy, Instant expiresAt) {
}
