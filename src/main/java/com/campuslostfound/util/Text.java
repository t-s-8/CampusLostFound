package com.campuslostfound.util;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

public final class Text {
    public static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "the", "and", "or", "in", "on", "at", "to", "for",
            "with", "by", "of", "from", "is", "it", "this", "that", "was",
            "were", "has", "have", "had", "found", "lost", "left", "some",
            "near", "not", "no", "but", "its", "his", "her", "their", "there",
            "into", "over", "under", "very", "one", "two", "who", "what"
    );

    public static final int MIN_KEYWORD_LENGTH = 3;

    private Text() {
    }

    public static String normalise(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    public static boolean same(String one, String other) {
        return normalise(one).equals(normalise(other));
    }

    public static Set<String> keywords(String text) {
        Set<String> words = new LinkedHashSet<>();
        if (text == null) {
            return words;
        }
        String cleaned = text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\s]", " ");
        for (String word : cleaned.split("\\s+")) {
            if (word.length() >= MIN_KEYWORD_LENGTH && !STOP_WORDS.contains(word)) {
                words.add(word);
            }
        }
        return words;
    }

    public static double overlap(Set<String> one, Set<String> other) {
        if (one == null || other == null || one.isEmpty() || other.isEmpty()) {
            return 0.0;
        }
        Set<String> shared = new LinkedHashSet<>(one);
        shared.retainAll(other);
        return (2.0 * shared.size()) / (one.size() + other.size());
    }

    public static java.util.List<String> sharedKeywords(String one, String other) {
        Set<String> shared = keywords(one);
        shared.retainAll(keywords(other));
        java.util.List<String> sorted = new java.util.ArrayList<>(shared);
        java.util.Collections.sort(sorted);
        return sorted;
    }
}
