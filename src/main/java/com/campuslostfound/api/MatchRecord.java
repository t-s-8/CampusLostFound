package com.campuslostfound.api;

import com.campuslostfound.model.Match;
import com.campuslostfound.model.MatchBreakdown;

import java.time.LocalDateTime;

public record MatchRecord(int matchId, double score, String status, LocalDateTime createdAt,
                          ItemRecord lostItem, ItemRecord foundItem, String breakdown) {
    public static MatchRecord from(Match m, ItemRecord lost, ItemRecord found) {
        return from(m, lost, found, null);
    }

    public static MatchRecord from(Match m, ItemRecord lost, ItemRecord found, MatchBreakdown breakdown) {
        return new MatchRecord(m.getMatchId(), m.getScore(), m.getStatus().name(), m.getCreatedAt(), lost, found,
                breakdown == null ? null : breakdown.describe());
    }
}
