package com.campuslostfound.dsa;

import com.campuslostfound.exception.InvalidMatchException;
import com.campuslostfound.model.FoundItem;
import com.campuslostfound.model.Item;
import com.campuslostfound.model.LostItem;
import com.campuslostfound.model.Match;
import com.campuslostfound.model.MatchBreakdown;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("MatchAlgorithm (5-Criteria Scoring) Tests")
class MatchAlgorithmTest {

    private MatchAlgorithm algorithm;

    @BeforeEach
    void setUp() {
        algorithm = new MatchAlgorithm();
    }

    @Test
    @DisplayName("Verify fixed weights constants")
    void testFixedWeights() {
        assertEquals(20.0, MatchAlgorithm.CATEGORY_WEIGHT);
        assertEquals(25.0, MatchAlgorithm.LOCATION_WEIGHT);
        assertEquals(15.0, MatchAlgorithm.DATE_WEIGHT);
        assertEquals(15.0, MatchAlgorithm.NAME_WEIGHT);
        assertEquals(25.0, MatchAlgorithm.DESCRIPTION_WEIGHT);
        assertEquals(100.0, MatchAlgorithm.MAX_SCORE);
        assertEquals(70.0, MatchAlgorithm.MATCH_THRESHOLD);
        assertEquals(50.0, Match.SUGGESTION_THRESHOLD);
    }

    @Test
    @DisplayName("Perfect match reaches maximum score of 100.0")
    void testPerfectMatchScores100() {
        LocalDate date = LocalDate.of(2026, 10, 15);
        Item lost = new LostItem(1, 10, 1, "Blue Hydro Flask", "Accessories",
                "32oz bottle with stickers", date);
        Item found = new FoundItem(2, 20, 1, "Blue Hydro Flask", "Accessories",
                "32oz bottle with stickers", date);

        Match match = algorithm.compare(lost, found);
        assertEquals(100.0, match.getScore(), 0.01);
        assertTrue(match.isPossibleMatch());
    }

    @Test
    @DisplayName("Completely disjoint items score 0.0")
    void testCompletelyDisjointItemsScoreZero() {
        Item lost = new LostItem(1, 10, 1, "Graphing Calculator TI-84", "Electronics",
                "Black plastic casing with keyboard", LocalDate.of(2026, 1, 1));
        Item found = new FoundItem(2, 20, 2, "Woolen Winter Scarf", "Clothing",
                "Red knit scarf with fringes", LocalDate.of(2026, 6, 1));

        Match match = algorithm.compare(lost, found);
        assertEquals(0.0, match.getScore(), 0.01);
        assertFalse(match.isPossibleMatch());
    }

    @Test
    @DisplayName("Category weight calculation: 20 points for match, 0 for mismatch")
    void testCategoryScoring() {
        LocalDate date = LocalDate.of(2026, 10, 15);
        Item lost = new LostItem(1, 10, 1, "Water Bottle", "Accessories", "Bottle", date);
        Item foundSameCat = new FoundItem(2, 20, 2, "Umbrella", "accessories", "Rain umbrella", date);
        Item foundDiffCat = new FoundItem(3, 20, 2, "Umbrella", "Clothing", "Rain umbrella", date);

        assertEquals(20.0, algorithm.calculateCategoryScore(lost, foundSameCat));
        assertEquals(0.0, algorithm.calculateCategoryScore(lost, foundDiffCat));
    }

    @Test
    @DisplayName("Location weight calculation: 25 points for match, 0 for mismatch")
    void testLocationScoring() {
        LocalDate date = LocalDate.of(2026, 10, 15);
        Item lost = new LostItem(1, 10, 5, "Keys", "Keys", "Dorm keys", date);
        Item foundSameLoc = new FoundItem(2, 20, 5, "Keychain", "Keys", "Set of keys", date);
        Item foundDiffLoc = new FoundItem(3, 20, 6, "Keychain", "Keys", "Set of keys", date);

        assertEquals(25.0, algorithm.calculateLocationScore(lost, foundSameLoc));
        assertEquals(0.0, algorithm.calculateLocationScore(lost, foundDiffLoc));
    }

    @Test
    @DisplayName("Date proximity scoring decay: 15 pts (0 days) down to 0 pts (>14 days)")
    void testDateScoringDecay() {
        LocalDate baseDate = LocalDate.of(2026, 10, 10);
        Item lost = new LostItem(1, 10, 1, "Item", "Cat", "Desc", baseDate);

        Item found0Days = new FoundItem(2, 20, 1, "Item", "Cat", "Desc", baseDate);
        assertEquals(15.0, algorithm.calculateDateScore(lost, found0Days));

        Item found2Days = new FoundItem(3, 20, 1, "Item", "Cat", "Desc", baseDate.plusDays(2));
        assertEquals(12.0, algorithm.calculateDateScore(lost, found2Days));

        Item found4Days = new FoundItem(4, 20, 1, "Item", "Cat", "Desc", baseDate.plusDays(4));
        assertEquals(9.0, algorithm.calculateDateScore(lost, found4Days));

        Item found7Days = new FoundItem(5, 20, 1, "Item", "Cat", "Desc", baseDate.plusDays(7));
        assertEquals(6.0, algorithm.calculateDateScore(lost, found7Days));

        Item found10Days = new FoundItem(6, 20, 1, "Item", "Cat", "Desc", baseDate.plusDays(10));
        assertEquals(3.0, algorithm.calculateDateScore(lost, found10Days));

        Item found30Days = new FoundItem(7, 20, 1, "Item", "Cat", "Desc", baseDate.plusDays(30));
        assertEquals(0.0, algorithm.calculateDateScore(lost, found30Days));
    }

    @Test
    @DisplayName("Text token Jaccard similarity and partial description handling")
    void testTextSimilarityAndNullHandling() {
        Item lost = new LostItem(1, 10, 1, "Apple MacBook Pro Charger", "Electronics", null, LocalDate.now());
        Item found = new FoundItem(2, 20, 1, "Apple Charger 85W MacBook", "Electronics", "", LocalDate.now());

        double nameScore = algorithm.calculateNameScore(lost, found);
        assertTrue(nameScore > 10.0, "Substantial token overlap should give high name score");

        assertEquals(0.0, algorithm.calculateDescriptionScore(lost, found));

        lost.setDescription("White rectangular power brick with MagSafe 3 cable");
        found.setDescription("White MagSafe charger found in study room");
        double descScore = algorithm.calculateDescriptionScore(lost, found);
        assertTrue(descScore > 0.0 && descScore <= MatchAlgorithm.DESCRIPTION_WEIGHT);
    }

    @Test
    @DisplayName("Realistic possible match exceeds 70.0 threshold")
    void testPossibleMatchThreshold() {
        LocalDate date = LocalDate.of(2026, 10, 12);
        Item lost = new LostItem(1, 10, 3, "Dell 65W USB-C Laptop Charger", "Electronics",
                "Black oval AC adapter with USB-C connector", date);

        Item found = new FoundItem(2, 20, 3, "Dell Laptop Power Adapter", "Electronics",
                "Black Dell USB-C adapter found plugged into socket", date);

        Match match = algorithm.compare(lost, found);
        assertTrue(match.getScore() >= 70.0, "Expected score >= 70, got: " + match.getScore());
        assertTrue(match.isPossibleMatch());
    }

    @Test
    @DisplayName("Comparison symmetry: compare(lost, found) equals compare(found, lost)")
    void testComparisonSymmetry() {
        LocalDate date = LocalDate.of(2026, 10, 12);
        Item lost = new LostItem(1, 10, 3, "Dell 65W Laptop Charger", "Electronics", "Black charger", date);
        Item found = new FoundItem(2, 20, 3, "Dell Laptop Adapter", "Electronics", "Black power unit", date);

        Match m1 = algorithm.compare(lost, found);
        Match m2 = algorithm.compare(found, lost);

        assertEquals(m1.getScore(), m2.getScore(), 0.01);
        assertEquals(m1.getLostItemId(), m2.getLostItemId());
        assertEquals(m1.getFoundItemId(), m2.getFoundItemId());
    }

    @Test
    @DisplayName("Category is one value whatever the case or spacing")
    void testCategoryIgnoresCaseAndSpacing() {
        LocalDate date = LocalDate.of(2026, 12, 21);
        Item lost = new LostItem(1, 10, 1, "Black leather wallet", "personal belongings", "wallet", date);
        Item found = new FoundItem(2, 20, 2, "Black Leather Wallet", "  Personal   Belongings ", "wallet", date);

        assertEquals(MatchAlgorithm.CATEGORY_WEIGHT, algorithm.calculateCategoryScore(lost, found));
    }

    @Test
    @DisplayName("The five weights add up to exactly 100")
    void testWeightsSumTo100() {
        assertEquals(100.0, MatchAlgorithm.CATEGORY_WEIGHT + MatchAlgorithm.LOCATION_WEIGHT
                + MatchAlgorithm.DATE_WEIGHT + MatchAlgorithm.NAME_WEIGHT + MatchAlgorithm.DESCRIPTION_WEIGHT);
    }

    @Test
    @DisplayName("Shared description key words score, unrelated ones do not")
    void testDescriptionKeywordsCarryWeight() {
        LocalDate date = LocalDate.of(2026, 12, 21);
        Item lost = new LostItem(1, 10, 1, "Black leather wallet", "Personal Belongings",
                "black leather wallet with brown stitching, a library card and a bus pass inside", date);
        Item sharesKeywords = new FoundItem(2, 20, 2, "Bifold wallet", "Personal Belongings",
                "Bifold wallet with a library card and a bus ticket inside", date);
        Item sharesNothing = new FoundItem(3, 30, 3, "Blue umbrella", "Accessories",
                "Folding umbrella left by the door", date);

        double related = algorithm.calculateDescriptionScore(lost, sharesKeywords);
        assertEquals(0.0, algorithm.calculateDescriptionScore(lost, sharesNothing));
        assertTrue(related > 10.0, "Shared words like library and card should earn real points, got " + related);
        assertTrue(related <= MatchAlgorithm.DESCRIPTION_WEIGHT);
    }

    @Test
    @DisplayName("The breakdown shows the five parts and adds up to the score")
    void testBreakdownAddsUpToScore() {
        LocalDate date = LocalDate.of(2026, 12, 21);
        Item lost = new LostItem(1, 10, 5, "Black leather wallet", "personal belongings",
                "black leather wallet with brown stitching, a library card and a bus pass inside", date);
        Item found = new FoundItem(2, 20, 4, "Black Leather Wallet", "Personal Belongings",
                "Bifold wallet with a library card and a folded bus ticket inside, no cash.", date);

        Match match = algorithm.compare(lost, found);
        MatchBreakdown breakdown = match.getBreakdown();

        assertNotNull(breakdown);
        assertEquals(match.getScore(), breakdown.total(), 0.01);
        assertTrue(breakdown.describe().startsWith("category "), breakdown.describe());
        assertTrue(breakdown.describe().endsWith(String.format(java.util.Locale.ROOT, "%.1f", match.getScore())),
                breakdown.describe());
        assertTrue(breakdown.sharedKeywords().contains("library"), breakdown.sharedKeywords().toString());
    }

    @Test
    @DisplayName("A near miss lands in the low confidence band instead of scoring nothing")
    void testLowConfidenceBand() {
        LocalDate date = LocalDate.of(2026, 12, 21);
        // The exact pair from the live site: the lost wallet was filed at a different
        // campus location from the found one, and used to score nothing visible.
        Item lost = new LostItem(30002, 1, 5, "Black leather wallet", "personal belongings",
                "black leather wallet with brown stitching, a library card and a bus pass inside", date);
        Item found = new FoundItem(4, 5, 4, "Black Leather Wallet", "Personal Belongings",
                "Bifold wallet with a library card and a folded bus ticket inside, no cash.", date);

        Match match = algorithm.compare(lost, found);
        assertTrue(match.isLowConfidence(), "Expected a low confidence score, got " + match.getScore());
        assertFalse(match.isPossibleMatch());

        // Move the found item to the same location and the same pair is a real match.
        Item sameLocation = new FoundItem(4, 5, 5, "Black Leather Wallet", "Personal Belongings",
                "Bifold wallet with a library card and a folded bus ticket inside, no cash.", date);
        Match strong = algorithm.compare(lost, sameLocation);
        assertTrue(strong.isPossibleMatch(), "Same location should match, got " + strong.getScore());
    }

    @Test
    @DisplayName("Rejects comparisons between same items and items of identical type")
    void testInvalidComparisons() {
        LocalDate date = LocalDate.now();
        Item lost1 = new LostItem(1, 10, 1, "Keys", "Keys", "Keys", date);
        Item lost2 = new LostItem(2, 11, 1, "Bag", "Bags", "Bag", date);
        Item found1 = new FoundItem(3, 20, 1, "Keys", "Keys", "Keys", date);
        Item sameAsLost1 = new FoundItem(1, 20, 1, "Keys", "Keys", "Keys", date);

        assertThrows(InvalidMatchException.class, () -> algorithm.compare(lost1, sameAsLost1));

        assertThrows(InvalidMatchException.class, () -> algorithm.compare(lost1, lost2));

        assertThrows(InvalidMatchException.class, () -> algorithm.compare(lost1, null));
        assertThrows(InvalidMatchException.class, () -> algorithm.compare(null, found1));
    }
}
