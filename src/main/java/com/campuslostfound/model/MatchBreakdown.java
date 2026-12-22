package com.campuslostfound.model;

import java.util.List;
import java.util.Locale;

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
