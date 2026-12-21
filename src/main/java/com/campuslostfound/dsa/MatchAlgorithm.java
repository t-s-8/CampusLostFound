package com.campuslostfound.dsa;

import com.campuslostfound.exception.InvalidMatchException;
import com.campuslostfound.model.Categories;
import com.campuslostfound.model.Item;
import com.campuslostfound.model.ItemType;
import com.campuslostfound.model.Match;
import com.campuslostfound.model.MatchBreakdown;
import com.campuslostfound.model.MatchStatus;
import com.campuslostfound.util.Text;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

/**
 * Scores a lost report against a found report out of 100.
 *
 * <p>Five weighted parts, and they add up to exactly 100:
 *
 * <pre>
 *   category     20   the same category, whatever the case or spacing
 *   location     25   the same campus location
 *   date         15   15 same day, 12 within 2 days, 9 within 5, 6 within 7, 3 within 14
 *   name         15   shared key words in the two names
 *   description  25   shared key words in the two descriptions
 * </pre>
 *
 * <p>The description carries more weight than it used to, because it is where a student
 * writes the words that actually identify the item ("brown stitching", "library card",
 * "bus pass"). Every part is a plain number, so every score can be shown as the five
 * numbers that produced it.
 */
public class MatchAlgorithm {

    public static final double CATEGORY_WEIGHT = MatchBreakdown.CATEGORY_MAX;
    public static final double LOCATION_WEIGHT = MatchBreakdown.LOCATION_MAX;
    public static final double DATE_WEIGHT = MatchBreakdown.DATE_MAX;
    public static final double NAME_WEIGHT = MatchBreakdown.NAME_MAX;
    public static final double DESCRIPTION_WEIGHT = MatchBreakdown.DESCRIPTION_MAX;

    public static final double MAX_SCORE = 100.0;
    public static final double MATCH_THRESHOLD = 70.0;

    public Match compare(Item item1, Item item2) {
        if (item1 == null || item2 == null) {
            throw new InvalidMatchException("Both items must be non-null for comparison.");
        }

        if (item1.getItemId() > 0 && item1.getItemId() == item2.getItemId()) {
            throw new InvalidMatchException("Cannot compare an item with itself (ID: " + item1.getItemId() + ").");
        }

        if (item1.getItemType() == item2.getItemType()) {
            throw new InvalidMatchException("Invalid comparison: Both items have type " + item1.getItemType() +
                    ". A match must connect exactly one LOST item and one FOUND item.");
        }

        Item lostItem = item1.getItemType() == ItemType.LOST ? item1 : item2;
        Item foundItem = item1.getItemType() == ItemType.FOUND ? item1 : item2;

        MatchBreakdown breakdown = new MatchBreakdown(
                calculateCategoryScore(lostItem, foundItem),
                calculateLocationScore(lostItem, foundItem),
                calculateDateScore(lostItem, foundItem),
                calculateNameScore(lostItem, foundItem),
                calculateDescriptionScore(lostItem, foundItem),
                Text.sharedKeywords(lostItem.getDescription(), foundItem.getDescription()));

        double totalScore = Math.min(MAX_SCORE, Math.max(0.0, breakdown.total()));
        totalScore = Math.round(totalScore * 100.0) / 100.0;

        Match match = new Match(0, lostItem.getItemId(), foundItem.getItemId(), totalScore,
                MatchStatus.PENDING, LocalDateTime.now());
        // The breakdown travels with the match so the page can show the working, but it is
        // never written to the database: it is a view of the two items, not a fact of its own.
        match.setBreakdown(breakdown);
        return match;
    }

    /**
     * The same category, whatever the case or spacing.
     *
     * <p>Both sides are reduced to the canonical category name first, so "personal
     * belongings", "Personal Belongings" and " PERSONAL  BELONGINGS " are one value.
     * Values that are not on the list at all (older rows, or a category a future version
     * adds) are still compared fairly, by the same normalised text.
     */
    public double calculateCategoryScore(Item lost, Item found) {
        if (lost.getCategory() == null || found.getCategory() == null) {
            return 0.0;
        }
        String one = Categories.canonical(lost.getCategory());
        String other = Categories.canonical(found.getCategory());
        if (one != null && other != null) {
            return one.equals(other) ? CATEGORY_WEIGHT : 0.0;
        }
        return Text.same(lost.getCategory(), found.getCategory()) ? CATEGORY_WEIGHT : 0.0;
    }

    public double calculateLocationScore(Item lost, Item found) {
        if (lost.getLocationId() > 0 && lost.getLocationId() == found.getLocationId()) {
            return LOCATION_WEIGHT;
        }
        return 0.0;
    }

    public double calculateDateScore(Item lost, Item found) {
        if (lost.getItemDate() == null || found.getItemDate() == null) {
            return 0.0;
        }
        long daysDiff = Math.abs(ChronoUnit.DAYS.between(lost.getItemDate(), found.getItemDate()));
        if (daysDiff == 0) {
            return DATE_WEIGHT;
        } else if (daysDiff <= 2) {
            return 12.0;
        } else if (daysDiff <= 5) {
            return 9.0;
        } else if (daysDiff <= 7) {
            return 6.0;
        } else if (daysDiff <= 14) {
            return 3.0;
        }
        return 0.0;
    }

    public double calculateNameScore(Item lost, Item found) {
        return round2(keywordOverlap(lost.getName(), found.getName()) * NAME_WEIGHT);
    }

    /**
     * How much of the distinctive vocabulary the two descriptions share.
     *
     * <p>Stop words and words of one or two letters are dropped, then the shared key
     * words are measured against the words on both sides. A description that names the
     * same details as the other one ("library card", "bus pass") scores near the full
     * 25; two descriptions that share nothing score 0.
     */
    public double calculateDescriptionScore(Item lost, Item found) {
        return round2(keywordOverlap(lost.getDescription(), found.getDescription()) * DESCRIPTION_WEIGHT);
    }

    /** Shared key words as a fraction of all key words on both sides, 0.0 to 1.0. */
    public static double keywordOverlap(String one, String other) {
        Set<String> left = Text.keywords(one);
        Set<String> right = Text.keywords(other);
        return Text.overlap(left, right);
    }

    /** The key words two texts share, alphabetically. Shown next to a score so a reader can see why. */
    public static List<String> sharedKeywords(String one, String other) {
        return Text.sharedKeywords(one, other);
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
