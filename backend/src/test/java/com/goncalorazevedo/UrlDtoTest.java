package com.goncalorazevedo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UrlDtoTest {
    private static final URI URL = URI.create("https://example.com/path");

    @ParameterizedTest
    @ValueSource(strings = {
            "a", "my-link", "2026", "bakomitu",
            "abcdefghijklmnopqrstuvwxyz012345", // 32 characters
            "me-2", "login1", "my-create" // only exact reserved names are blocked
    })
    void acceptsValidSlugs(String slug) {
        assertEquals(slug, new UrlDto(URL, slug, null).slug());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Upper", "with space", "a/b", "a.b", "a_b", "slug+", "café", "a\nb",
            "abcdefghijklmnopqrstuvwxyz0123456" // 33 characters
    })
    void rejectsMalformedSlugs(String slug) {
        assertThrows(IllegalArgumentException.class, () -> new UrlDto(URL, slug, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"me", "csrf", "create", "login", "logout", "oauth2", "error", "actuator", " me "})
    void rejectsReservedSlugs(String slug) {
        assertThrows(IllegalArgumentException.class, () -> new UrlDto(URL, slug, null));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "\t\n"})
    void treatsMissingOrBlankSlugAsNull(String slug) {
        assertNull(new UrlDto(URL, slug, null).slug());
    }

    @Test
    void trimsSlug() {
        assertEquals("my-link", new UrlDto(URL, "  my-link ", null).slug());
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://example.com", "https://example.com:8443/a?b=c#d", "HTTPS://example.com"})
    void acceptsHttpUrls(String url) {
        assertEquals(URI.create(url), new UrlDto(URI.create(url), null, null).url());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
            "", "example.com", "/path", "//example.com", // no scheme
            "javascript:alert(1)", "ftp://example.com", "file:///etc/passwd",
            "https:///path", "https:example.com" // no host
    })
    void rejectsInvalidUrls(String url) {
        URI uri = url == null ? null : URI.create(url);
        assertThrows(IllegalArgumentException.class, () -> new UrlDto(uri, null, null));
    }

    @Test
    void isPermanentUnlessTemporaryIsRequested() {
        assertFalse(new UrlDto(URL, null, null).temporary());
        assertFalse(new UrlDto(URL, null, false).temporary());
        assertTrue(new UrlDto(URL, null, true).temporary());
    }
}
