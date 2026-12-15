package com.goncalorazevedo;

import org.junit.jupiter.api.RepeatedTest;

import static org.junit.jupiter.api.Assertions.assertTrue;

class AppTest {
    @RepeatedTest(100)
    void generatedSlugsArePronounceableAndRoutable() {
        String slug = App.newSlug();
        assertTrue(slug.matches("([bdfghjklmnprstvz][aeiou]){4}"), slug);
        assertTrue(slug.matches(App.SLUG_REGEX), slug);
    }
}
