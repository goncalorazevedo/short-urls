package com.goncalorazevedo;

import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.sync.RedisCommands;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

@SpringBootApplication
@RestController
public class App {
    private static final String CONSONANTS = "bdfghjklmnprstvz";
    private static final String VOWELS = "aeiou";
    private static final int SYLLABLES = 4;
    private static final int MAX_ATTEMPTS = 5;
    private static final SecureRandom RANDOM = new SecureRandom();

    public static final String SLUG_PATH = "/{slug:(?:[" + CONSONANTS + "][" + VOWELS + "]){" + SYLLABLES + "}}";

    // Redis layout: hash "url:{slug}" with fields url, createdBy, createdAt.
    private static final String KEY_PREFIX = "url:";

    @Autowired
    StatefulRedisConnection<String, String> redisConnection;

    @GetMapping(SLUG_PATH)
    public ResponseEntity<Void> redirect(@PathVariable("slug") String slug) {
        String url = redisConnection.sync().hget(KEY_PREFIX + slug, "url");
        if (url == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(url)).build();
    }

    @GetMapping(SLUG_PATH + "+")
    public UrlInfo info(@PathVariable("slug") String slug) {
        Map<String, String> entry = redisConnection.sync().hgetall(KEY_PREFIX + slug);
        if (entry.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return new UrlInfo(entry.get("url"), Instant.parse(entry.get("createdAt")), entry.get("createdBy"));
    }

    @GetMapping("/me")
    public Map<String, Object> me(@AuthenticationPrincipal OAuth2User user) {
        return Map.of(
                "login", Objects.requireNonNullElse(user.getAttribute("login"), user.getName()),
                "avatarUrl", Objects.requireNonNullElse(user.getAttribute("avatar_url"), ""));
    }

    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken token) {
        return token;
    }

    @PostMapping("/create")
    public String create(@AuthenticationPrincipal OAuth2User user, @RequestBody UrlDto urlDto) {
        RedisCommands<String, String> redis = redisConnection.sync();
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            String slug = newSlug();
            String key = KEY_PREFIX + slug;
            if (redis.hsetnx(key, "url", urlDto.url().toString())) {
                redis.hset(key, Map.of(
                        "createdBy", Objects.requireNonNullElse(user.getAttribute("login"), user.getName()),
                        "createdAt", Instant.now().toString()));
                return slug;
            }
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Could not allocate a unique slug");
    }

    static String newSlug() {
        char[] chars = new char[SYLLABLES * 2];
        for (int i = 0; i < chars.length; i += 2) {
            chars[i] = CONSONANTS.charAt(RANDOM.nextInt(CONSONANTS.length()));
            chars[i + 1] = VOWELS.charAt(RANDOM.nextInt(VOWELS.length()));
        }
        return new String(chars);
    }

    public static void main(String[] args) {
        SpringApplication.run(App.class, args);
    }
}
