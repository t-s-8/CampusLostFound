package com.campuslostfound.model;

import java.util.List;
import java.util.Locale;

/**
 * Why a pair scored what it did: one number per criterion.
 *
 * <p>The score is a sum of five weighted parts, so the explanation is just those five
 * numbers. This is built while comparing and never stored, because it is derived from
 * the two items: it can always be recomputed, and it can never drift away from the score
 * it explains.
 *
 * <p>The maximum each part can earn lives here, and {@code MatchAlgorithm} reads its
 * weights from these constants, so the totals on the screen and the weights in the code
 * cannot disagree.
 */
public record MatchBreakdown(double category, double location, double date, double name, double description,
                             List<String> sharedKeywords) {

    public static final double CATEGORY_MAX = 20.0;
    public static final double LOCATION_MAX = 25.0;
    public static final double DATE_MAX = 15.0;
    public static final double NAME_MAX = 15.0;
    public static final double DESCRIPTION_MAX = 25.0;

    public double total() {
        double sum = category + location + date + name + description;
        return Math.round(sum * 100.0) / 100.0;
    }

    /**
     * One line a student can read out loud: each part out of its maximum, then the total.
     * "category 20.0/20 + location 0.0/25 + date 15.0/15 + name 15.0/15 + description 13.2/25 = 63.2"
     */
    public String describe() {
        return String.format(Locale.ROOT,
                "category %.1f/%.0f + location %.1f/%.0f + date %.1f/%.0f + name %.1f/%.0f + description %.1f/%.0f = %.1f",
                category, CATEGORY_MAX,
                location, LOCATION_MAX,
                date, DATE_MAX,
                name, NAME_MAX,
                description, DESCRIPTION_MAX,
                total());
    }
}
