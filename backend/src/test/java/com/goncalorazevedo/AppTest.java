package com.goncalorazevedo;

import org.junit.jupiter.api.RepeatedTest;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppTest {
    @RepeatedTest(100)
    void generatedSlugsArePronounceableAndRoutable() {
        String slug = App.newSlug();
        assertTrue(slug.matches("([bdfghjklmnprstvz][aeiou]){4}"), slug);
        assertTrue(slug.matches(App.SLUG_REGEX), slug);
    }

    @Test
    void appPathsAreReservedSlugs() {
        for (String path : new String[]{"me", "csrf", "create", "links", "login", "logout", "oauth2", "error", "actuator"}) {
            assertFalse(path.matches(App.SLUG_REGEX), path);
        }
        assertTrue("linksy".matches(App.SLUG_REGEX));
    }
}
