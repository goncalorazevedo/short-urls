package com.goncalorazevedo;

import io.lettuce.core.HSetExArgs;
import io.lettuce.core.RedisFuture;
import io.lettuce.core.ScanArgs;
import io.lettuce.core.ScanIterator;
import io.lettuce.core.api.StatefulRedisConnection;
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
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@SpringBootApplication
@RestController
public class App {
    private static final String CONSONANTS = "bdfghjklmnprstvz";
    private static final String VOWELS = "aeiou";
    private static final int SYLLABLES = 4;
    private static final int MAX_ATTEMPTS = 5;
    private static final SecureRandom RANDOM = new SecureRandom();

    // Covers generated and custom slugs, minus the paths the app itself uses. Keep in sync with nginx.conf.
    public static final String SLUG_REGEX =
            "(?!(?:me|csrf|create|links|login|logout|oauth2|error|actuator)$)[a-z0-9-]{1,32}";
    public static final String SLUG_PATH = "/{slug:" + SLUG_REGEX + "}";

    // Redis layout: hash "url:{slug}" with fields url, createdBy, createdAt, expiresAt.
    private static final String KEY_PREFIX = "url:";
    private static final Duration TEMPORARY_TTL = Duration.ofHours(24);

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
        String expiresAt = entry.get("expiresAt");
        return new UrlInfo(
                entry.get("url"),
                Instant.parse(entry.get("createdAt")),
                entry.get("createdBy"),
                expiresAt == null ? null : Instant.parse(expiresAt));
    }

    @DeleteMapping(SLUG_PATH)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("slug") String slug) {
        if (redisConnection.sync().del(KEY_PREFIX + slug) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/links")
    public List<LinkSummary> links() throws InterruptedException {
        var keys = ScanIterator.scan(redisConnection.sync(), ScanArgs.Builder.matches(KEY_PREFIX + "*").limit(500));
        List<Map.Entry<String, RedisFuture<Map<String, String>>>> pending = new ArrayList<>();
        while (keys.hasNext()) {
            String key = keys.next();
            pending.add(Map.entry(key.substring(KEY_PREFIX.length()), redisConnection.async().hgetall(key)));
        }
        List<LinkSummary> links = new ArrayList<>();
        for (var p : pending) {
            Map<String, String> entry;
            try {
                entry = p.getValue().get(5, TimeUnit.SECONDS);
            } catch (ExecutionException | TimeoutException e) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Could not read links", e);
            }
            // Skips links that expired between the SCAN and the HGETALL
            if (entry.isEmpty()) continue;
            String expiresAt = entry.get("expiresAt");
            links.add(new LinkSummary(
                    p.getKey(),
                    entry.get("url"),
                    Instant.parse(entry.get("createdAt")),
                    entry.get("createdBy"),
                    expiresAt == null ? null : Instant.parse(expiresAt)));
        }
        links.sort(Comparator.comparing(LinkSummary::creationDate).reversed());
        return links;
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
        if (urlDto.slug() != null) {
            if (!save(urlDto.slug(), urlDto, user)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Slug is already taken");
            }
            return urlDto.slug();
        }
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            String slug = newSlug();
            if (save(slug, urlDto, user)) {
                return slug;
            }
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Could not allocate a unique slug");
    }

    /** Returns false, leaving the existing link untouched, if the slug is taken. */
    private boolean save(String slug, UrlDto urlDto, OAuth2User user) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        Map<String, String> fields = new HashMap<>(Map.of(
                "url", urlDto.url().toString(),
                "createdBy", Objects.requireNonNullElse(user.getAttribute("login"), user.getName()),
                "createdAt", now.toString()));
        HSetExArgs args = new HSetExArgs().fnx();
        if (urlDto.temporary()) {
            Instant expiresAt = now.plus(TEMPORARY_TTL);
            fields.put("expiresAt", expiresAt.toString());
            args.pxAt(expiresAt);
        }
        return redisConnection.sync().hsetex(KEY_PREFIX + slug, args, fields) == 1;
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
