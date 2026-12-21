package com.campuslostfound.model;

import com.campuslostfound.util.Text;

import java.util.List;

/**
 * The campus item categories, in one place.
 *
 * <p>These are the eight the desktop report form and the search screen already offered;
 * the demo seed uses five of them (Electronics, Accessories, ID &amp; Cards, Books &amp;
 * Stationery, Personal Belongings). Nothing here is new. The point of this class is that
 * the browser form, the API and the desktop form all read the list from one constant, so
 * a category can never drift between them again.
 */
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

    /**
     * The canonical spelling of a category, or null when it is not one of ours.
     * Case, surrounding spaces and doubled spaces do not matter: "personal belongings"
     * and " Personal  Belongings " both come back as "Personal Belongings".
     */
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

    /**
     * The canonical spelling when we recognise the value, otherwise the value as typed.
     * Used when showing a category, so an older row saved as "personal belongings"
     * reads as "Personal Belongings" without rewriting the database.
     */
    public static String display(String value) {
        String canonical = canonical(value);
        if (canonical != null) {
            return canonical;
        }
        return value == null ? "" : value.trim();
    }

    /** The list as one sentence, for an error message that tells the user what to pick. */
    public static String describe() {
        return String.join(", ", ALL);
    }
}
