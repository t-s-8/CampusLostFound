package com.campuslostfound.model;

import com.campuslostfound.util.Text;

import java.util.List;

public final class Categories {
    public static final List<String> ALL = List.of(
            "Electronics",
            "Accessories",
            "ID & Cards",
            "Books & Stationery",
            "Personal Belongings",
            "Clothing",
            "Keys",
            "Other"
    );

    private Categories() {
    }

    public static String canonical(String value) {
        String wanted = Text.normalise(value);
        if (wanted.isEmpty()) {
            return null;
        }
        for (String category : ALL) {
            if (Text.normalise(category).equals(wanted)) {
                return category;
            }
        }
        return null;
    }

    public static String display(String value) {
        String canonical = canonical(value);
        if (canonical != null) {
            return canonical;
        }
        return value == null ? "" : value.trim();
    }

    public static String describe() {
        return String.join(", ", ALL);
    }
}
