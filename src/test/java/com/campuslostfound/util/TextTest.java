package com.campuslostfound.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Text: one set of rules for every comparison")
class TextTest {

    @Test
    @DisplayName("normalise trims, squeezes spaces and lowercases")
    void testNormalise() {
        assertEquals("personal belongings", Text.normalise("  Personal   Belongings "));
        assertEquals("", Text.normalise(null));
        assertEquals("", Text.normalise("   "));
    }

    @Test
    @DisplayName("same ignores case and spacing, and never throws on null")
    void testSame() {
        assertTrue(Text.same("Personal Belongings", "personal belongings"));
        assertTrue(Text.same(null, "  "));
        assertFalse(Text.same("Personal Belongings", "Accessories"));
        assertFalse(Text.same(null, "Accessories"));
    }

    @Test
    @DisplayName("keywords drop punctuation, stop words and very short words")
    void testKeywords() {
        Set<String> words = Text.keywords("Black leather wallet with brown stitching, a library card and a bus pass inside.");
        assertEquals(Set.of("black", "leather", "wallet", "brown", "stitching", "library", "card", "bus", "pass", "inside"),
                words);
        assertTrue(Text.keywords(null).isEmpty());
        assertTrue(Text.keywords("the a an of it").isEmpty());
    }

    @Test
    @DisplayName("overlap is 1.0 for the same words and 0.0 for none")
    void testOverlap() {
        assertEquals(1.0, Text.overlap(Set.of("wallet", "leather"), Set.of("wallet", "leather")), 0.001);
        assertEquals(0.0, Text.overlap(Set.of("wallet"), Set.of("umbrella")), 0.001);
        assertEquals(0.0, Text.overlap(Set.of(), Set.of("wallet")), 0.001);
        // One shared word out of three plus two: 2 * 1 / (3 + 2).
        assertEquals(0.4, Text.overlap(Set.of("wallet", "leather", "brown"), Set.of("wallet", "umbrella")), 0.001);
    }

    @Test
    @DisplayName("sharedKeywords lists the common words alphabetically")
    void testSharedKeywords() {
        assertEquals(List.of("bus", "card", "library"),
                Text.sharedKeywords("library card and bus pass", "bus ticket, library card"));
        assertTrue(Text.sharedKeywords(null, "wallet").isEmpty());
    }
}
