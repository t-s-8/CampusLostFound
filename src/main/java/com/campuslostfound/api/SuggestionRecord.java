package com.campuslostfound.api;

import com.campuslostfound.model.Match;
import com.campuslostfound.model.MatchBreakdown;

import java.util.List;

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
