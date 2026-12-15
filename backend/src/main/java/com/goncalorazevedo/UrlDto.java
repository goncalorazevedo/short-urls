package com.goncalorazevedo;

import java.net.URI;
import java.util.Locale;
import java.util.Set;

public record UrlDto(URI url, String slug, Boolean temporary) {
    private static final Set<String> ALLOWED_SCHEMES = Set.of("http", "https");

    public UrlDto {
        if (url == null) {
            throw new IllegalArgumentException("url is required");
        }
        String scheme = url.getScheme();
        if (scheme == null || !ALLOWED_SCHEMES.contains(scheme.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("url must use http or https");
        }
        if (url.getHost() == null || url.getHost().isBlank()) {
            throw new IllegalArgumentException("url must have a valid host");
        }
        // Optional: a missing or blank slug means "generate one"
        slug = slug == null || slug.isBlank() ? null : slug.trim();
        if (slug != null && !slug.matches(App.SLUG_REGEX)) {
            throw new IllegalArgumentException("slug is invalid or reserved");
        }
        // Optional: links are permanent by default
        temporary = Boolean.TRUE.equals(temporary);
    }
}
