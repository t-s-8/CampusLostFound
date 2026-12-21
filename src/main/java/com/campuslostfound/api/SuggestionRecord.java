package com.campuslostfound.api;

import com.campuslostfound.model.Match;
import com.campuslostfound.model.MatchBreakdown;

import java.util.List;

/**
 * A pair worth showing a student but not worth saving: it scored between 50 and the
 * 70 cut-off. Nothing is written to the database for these, so a suggestion can never be
 * claimed, confirmed or counted as a match.
 */
public record SuggestionRecord(double score, String confidence, String breakdown, List<String> keywords,
                               ItemRecord lostItem, ItemRecord foundItem) {

    public static SuggestionRecord from(Match match, ItemRecord lost, ItemRecord found) {
        MatchBreakdown breakdown = match.getBreakdown();
        return new SuggestionRecord(
                match.getScore(),
                "LOW",
                breakdown == null ? null : breakdown.describe(),
                breakdown == null ? List.of() : breakdown.sharedKeywords(),
                lost,
                found);
    }
}
