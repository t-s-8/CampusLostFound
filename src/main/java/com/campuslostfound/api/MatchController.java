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
        Map<Integer,Match> visible=new LinkedHashMap<>();
        if (user.isAdmin()) matches.getAllMatches().forEach(m -> visible.put(m.getMatchId(),m));
        else for (Item item : items.getItemsByReporter(user.getUserId())) {
            List<Match> found = item.getItemType()==ItemType.LOST
                    ? matches.getMatchesForLostItem(item.getItemId()) : matches.getMatchesForFoundItem(item.getItemId());
            found.forEach(m -> visible.put(m.getMatchId(),m));
        }
        if (visible.isEmpty()) return List.of();
        Map<Integer,Item> itemById = loadItems(visible.values());
        Map<Integer,Location> locationById = locations.findAllById();
        return visible.values().stream().sorted(Comparator.comparingDouble(Match::getScore).reversed())
                .map(m -> MatchRecord.from(m, itemRecord(m.getLostItemId(), itemById, locationById, user.getUserId()),
                        itemRecord(m.getFoundItemId(), itemById, locationById, user.getUserId()))).toList();
    }
    @PutMapping("/{id}/status")
    public Map<String,Boolean> updateStatus(@PathVariable int id, @RequestBody StatusRequest request, HttpSession session) {
        sessions.requireAdmin(session);
        try { return Map.of("updated",matches.updateMatchStatus(id,MatchStatus.valueOf(request.status().toUpperCase()))); }
        catch(Exception ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unknown match status."); }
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
    public record StatusRequest(String status) { }
}
