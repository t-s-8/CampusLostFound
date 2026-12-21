package com.campuslostfound.util;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * One place for the text rules the whole app shares.
 *
 * <p>Before this class the app trimmed in one place, lowercased in another and used
 * {@code equalsIgnoreCase} in a third, so the same two strings could count as equal on
 * one screen and different on another. That is how a report typed as "personal
 * belongings" could fail to meet a seeded "Personal Belongings". Every comparison of
 * text a person typed now goes through here, so case can no longer decide anything.
 */
public final class Text {

    /**
     * Words that say nothing about which item this is. They are dropped before two
     * descriptions are compared, so "found on the bench" does not look like a match.
     */
    public static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "the", "and", "or", "in", "on", "at", "to", "for",
            "with", "by", "of", "from", "is", "it", "this", "that", "was",
            "were", "has", "have", "had", "found", "lost", "left", "some",
            "near", "not", "no", "but", "its", "his", "her", "their", "there",
            "into", "over", "under", "very", "one", "two", "who", "what"
    );

    /** A word shorter than this cannot tell two items apart, so it is not a keyword. */
    public static final int MIN_KEYWORD_LENGTH = 3;

    private Text() {
    }

    /**
     * Trim, squeeze runs of spaces into one, and lowercase.
     * Two values that normalise to the same string are the same value.
     */
    public static String normalise(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    /** True when two pieces of text are the same once normalised. Case never matters. */
    public static boolean same(String one, String other) {
        return normalise(one).equals(normalise(other));
    }

    /**
     * The distinctive words in a name or a description: lowercased, punctuation
     * dropped, stop words and very short words removed.
     *
     * <p>"Black leather wallet with brown stitching, a library card" becomes
     * black, leather, wallet, brown, stitching, library, card.
     */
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

    /**
     * How much two sets of keywords overlap, from 0.0 to 1.0.
     *
     * <p>This is the Sorensen-Dice coefficient: twice the shared words divided by the
     * total words on both sides. 1.0 means the same vocabulary, 0.0 means nothing in
     * common. It matches the Jaccard index when both sides are the same length, and it
     * is fairer when one description is much longer than the other, which is exactly
     * the shape of a student's description next to a finder's one-liner.
     */
    public static double overlap(Set<String> one, Set<String> other) {
        if (one == null || other == null || one.isEmpty() || other.isEmpty()) {
            return 0.0;
        }
        Set<String> shared = new LinkedHashSet<>(one);
        shared.retainAll(other);
        return (2.0 * shared.size()) / (one.size() + other.size());
    }

    /** The keywords both texts have in common, alphabetically, for showing a reader why a pair scored. */
    public static java.util.List<String> sharedKeywords(String one, String other) {
        Set<String> shared = keywords(one);
        shared.retainAll(keywords(other));
        java.util.List<String> sorted = new java.util.ArrayList<>(shared);
        java.util.Collections.sort(sorted);
        return sorted;
    }
}
