package com.campuslostfound.api;

import com.campuslostfound.dao.LocationDAO;
import com.campuslostfound.model.*;
import com.campuslostfound.service.ItemService;
import com.campuslostfound.service.MatchService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@RestController
@RequestMapping("/api/matches")
public class MatchController {
    private final MatchService matches;
    private final ItemService items;
    private final LocationDAO locations;
    private final SessionAuth sessions;
    public MatchController(MatchService matches, ItemService items, LocationDAO locations, SessionAuth sessions) {
        this.matches=matches; this.items=items; this.locations=locations; this.sessions=sessions;
    }

    @GetMapping
    public List<MatchRecord> list(HttpSession session) {
        User user=sessions.requireUser(session);
        List<Match> visible = visibleMatches(user);
        if (visible.isEmpty()) return List.of();
        Map<Integer,Item> itemById = loadItems(visible);
        Map<Integer,Location> locationById = locations.findAllById();
        return visible.stream().sorted(Comparator.comparingDouble(Match::getScore).reversed())
                .map(m -> MatchRecord.from(m, itemRecord(m.getLostItemId(), itemById, locationById, user.getUserId()),
                        itemRecord(m.getFoundItemId(), itemById, locationById, user.getUserId()),
                        explain(m, itemById))).toList();
    }

    /**
     * Pairs that scored between 50 and 69 for this student.
     *
     * <p>These are not matches and are not saved: the response is computed when it is
     * asked for, so nothing in the database changes and nothing here can be claimed. A
     * pair that is already saved as a match is left out, because it appears in the list
     * above instead.
     */
    @GetMapping("/suggestions")
    public List<SuggestionRecord> suggestions(HttpSession session) {
        User user=sessions.requireUser(session);
        Set<String> alreadySaved = new HashSet<>();
        for (Match match : visibleMatches(user)) {
            alreadySaved.add(pairKey(match));
        }
        List<Match> low = new ArrayList<>();
        for (Match match : matches.findLowConfidenceMatchesForUser(user.getUserId())) {
            if (!alreadySaved.contains(pairKey(match))) {
                low.add(match);
            }
        }
        if (low.isEmpty()) return List.of();
        Map<Integer,Item> itemById = loadItems(low);
        Map<Integer,Location> locationById = locations.findAllById();
        return low.stream()
                .map(m -> SuggestionRecord.from(m, itemRecord(m.getLostItemId(), itemById, locationById, user.getUserId()),
                        itemRecord(m.getFoundItemId(), itemById, locationById, user.getUserId()))).toList();
    }

    @PutMapping("/{id}/status")
    public Map<String,Boolean> updateStatus(@PathVariable int id, @RequestBody StatusRequest request, HttpSession session) {
        sessions.requireAdmin(session);
        try { return Map.of("updated",matches.updateMatchStatus(id,MatchStatus.valueOf(request.status().toUpperCase()))); }
        catch(Exception ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unknown match status."); }
    }

    /** The matches this user may see: every match for an admin, their own items' matches for a student. */
    private List<Match> visibleMatches(User user) {
        Map<Integer,Match> visible=new LinkedHashMap<>();
        if (user.isAdmin()) matches.getAllMatches().forEach(m -> visible.put(m.getMatchId(),m));
        else for (Item item : items.getItemsByReporter(user.getUserId())) {
            List<Match> found = item.getItemType()==ItemType.LOST
                    ? matches.getMatchesForLostItem(item.getItemId()) : matches.getMatchesForFoundItem(item.getItemId());
            found.forEach(m -> visible.put(m.getMatchId(),m));
        }
        return new ArrayList<>(visible.values());
    }

    /** Both sides of every match, fetched with a single query instead of one lookup per row. */
    private Map<Integer,Item> loadItems(Collection<Match> matches) {
        Set<Integer> ids = new LinkedHashSet<>();
        for (Match match : matches) {
            ids.add(match.getLostItemId());
            ids.add(match.getFoundItemId());
        }
        Map<Integer,Item> byId = new HashMap<>();
        for (Item item : items.findByIds(ids)) {
            byId.put(item.getItemId(), item);
        }
        return byId;
    }
    private ItemRecord itemRecord(int id, Map<Integer,Item> itemById, Map<Integer,Location> locationById, int viewerUserId) {
        Item item=itemById.get(id);
        return item==null ? null : ItemRecord.from(item,locationById.get(item.getLocationId()),viewerUserId);
    }
    /** The five numbers behind a saved score, so the page can show the working. */
    private MatchBreakdown explain(Match match, Map<Integer,Item> itemById) {
        return matches.explain(itemById.get(match.getLostItemId()), itemById.get(match.getFoundItemId()));
    }
    private static String pairKey(Match match) {
        return match.getLostItemId() + "-" + match.getFoundItemId();
    }
    public record StatusRequest(String status) { }
}
