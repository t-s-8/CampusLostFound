package com.campuslostfound.service;

import com.campuslostfound.dao.ItemDAO;
import com.campuslostfound.dao.MatchDAO;
import com.campuslostfound.dsa.MatchAlgorithm;
import com.campuslostfound.dsa.MatchPriorityQueue;
import com.campuslostfound.model.Item;
import com.campuslostfound.model.ItemStatus;
import com.campuslostfound.model.ItemType;
import com.campuslostfound.model.Match;
import com.campuslostfound.model.MatchBreakdown;
import com.campuslostfound.model.MatchStatus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MatchService {

    private final MatchDAO matchDAO;
    private final ItemDAO itemDAO;
    private final MatchAlgorithm matchAlgorithm;

    public MatchService() {
        this(new MatchDAO(), new ItemDAO(), new MatchAlgorithm());
    }

    public MatchService(MatchDAO matchDAO, ItemDAO itemDAO, MatchAlgorithm matchAlgorithm) {
        this.matchDAO = matchDAO;
        this.itemDAO = itemDAO;
        this.matchAlgorithm = matchAlgorithm;
    }

    public List<Match> findAndRecordMatchesForItem(Item item) {
        if (item == null || item.getItemId() <= 0) {
            return new ArrayList<>();
        }

        ItemType candidateType = item.getItemType() == ItemType.LOST ? ItemType.FOUND : ItemType.LOST;
        List<Item> candidates = itemDAO.findByTypeAndStatus(candidateType, ItemStatus.ACTIVE);

        MatchPriorityQueue pq = new MatchPriorityQueue();

        for (Item candidate : candidates) {
            if (candidate.getItemId() != item.getItemId()) {
                try {
                    Match match = matchAlgorithm.compare(item, candidate);
                    pq.add(match);

                    if (match.isPossibleMatch()) {
                        matchDAO.create(match);
                    }
                } catch (Exception ignored) {
                }
            }
        }

        return pq.pollAll();
    }

    /**
     * Pairs for this student that are close but not close enough: 50 up to the 70 cut-off.
     *
     * <p>Nothing is written to the database for these. A pair scoring 68 is worth a look,
     * and hiding it made a near miss look like a report that had failed, but it is not a
     * match and must never be claimable, so it is recomputed on demand instead of stored.
     */
    public List<Match> findLowConfidenceMatchesForUser(int userId) {
        List<Item> mine = itemDAO.findByUserId(userId);
        if (mine == null || mine.isEmpty()) {
            return new ArrayList<>();
        }

        List<Item> activeLost = itemDAO.findByTypeAndStatus(ItemType.LOST, ItemStatus.ACTIVE);
        List<Item> activeFound = itemDAO.findByTypeAndStatus(ItemType.FOUND, ItemStatus.ACTIVE);

        Map<String, Match> best = new LinkedHashMap<>();
        for (Item item : mine) {
            // A report that has already been claimed or recovered is settled: it does not
            // go looking for new candidates.
            if (item.getStatus() != ItemStatus.ACTIVE && item.getStatus() != ItemStatus.MATCHED) {
                continue;
            }
            List<Item> candidates = item.getItemType() == ItemType.LOST ? activeFound : activeLost;
            for (Item candidate : candidates) {
                if (candidate.getItemId() == item.getItemId()) {
                    continue;
                }
                try {
                    Match match = matchAlgorithm.compare(item, candidate);
                    if (match.isLowConfidence()) {
                        // One row per pair, whether the student reported the lost side, the
                        // found side, or both.
                        best.putIfAbsent(pairKey(match), match);
                    }
                } catch (Exception ignored) {
                }
            }
        }

        List<Match> suggestions = new ArrayList<>(best.values());
        suggestions.sort(Comparator.comparingDouble(Match::getScore).reversed());
        return suggestions;
    }

    /**
     * The score breakdown for a pair, recomputed from the two items.
     *
     * <p>A saved match stores its score but not the five numbers behind it, so the page
     * asks for the working whenever it needs to show it.
     */
    public MatchBreakdown explain(Item one, Item other) {
        if (one == null || other == null) {
            return null;
        }
        try {
            return matchAlgorithm.compare(one, other).getBreakdown();
        } catch (Exception ex) {
            return null;
        }
    }

    public List<Match> getMatchesForLostItem(int lostItemId) {
        return matchDAO.findByLostItemId(lostItemId);
    }

    public List<Match> getMatchesForFoundItem(int foundItemId) {
        return matchDAO.findByFoundItemId(foundItemId);
    }

    public boolean updateMatchStatus(int matchId, MatchStatus status) {
        return matchDAO.updateStatus(matchId, status);
    }

    public List<Match> getAllMatches() {
        return matchDAO.findAll();
    }

    private static String pairKey(Match match) {
        return match.getLostItemId() + "-" + match.getFoundItemId();
    }
}
