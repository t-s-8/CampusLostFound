package com.campuslostfound.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Categories: one canonical spelling per campus category")
class CategoriesTest {

    @Test
    @DisplayName("Case and spacing do not decide which category a value is")
    void testCanonicalSpellings() {
        assertEquals("Personal Belongings", Categories.canonical("personal belongings"));
        assertEquals("Personal Belongings", Categories.canonical("  PERSONAL   BELONGINGS "));
        assertEquals("ID & Cards", Categories.canonical("id & cards"));
        assertNull(Categories.canonical("wallets"));
        assertNull(Categories.canonical(""));
        assertNull(Categories.canonical(null));
    }

    @Test
    @DisplayName("An unknown value is shown as typed rather than thrown away")
    void testDisplayFallsBackToTheTypedValue() {
        assertEquals("Personal Belongings", Categories.display("personal belongings"));
        assertEquals("Wallets", Categories.display(" Wallets "));
        assertEquals("", Categories.display(null));
    }

    @Test
    @DisplayName("The list holds the seeded categories, with no duplicates")
    void testTheSeedCategoriesAreOnTheList() {
        assertTrue(Categories.ALL.containsAll(List.of("Electronics", "Accessories", "ID & Cards",
                "Books & Stationery", "Personal Belongings")));
        assertEquals(Categories.ALL.size(), Categories.ALL.stream().distinct().count());
    }
}
