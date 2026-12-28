package za.co.gracekin.discovery;

import java.util.*;

/** Thread-safe demo store; decisions are scoped to the authenticated username. */
public final class DiscoveryStore {
    public enum Direction { LIKE, PASS }
    public enum Outcome { LIKED, PASSED, MATCHED, ALREADY_DECIDED }
    public record Profile(long id, String name, int age, String city, String denomination,
        String intention, String bio, List<String> interests, String portraitClass, boolean reciprocalLike) {
        public Profile { interests = List.copyOf(interests); }
    }
    public record SwipeResult(Outcome outcome, Profile profile) {}
    public record DiscoveryView(Profile current, int remaining, List<Profile> likes,
                                List<Profile> matches, int passedCount) {}
    private static final List<Profile> PROFILES = List.of(
        new Profile(1,"Thandi",29,"Johannesburg","Pentecostal","Marriage minded","Faith, family and finding joy in the little things.",List.of("Bible study","Travel","Worship"),"portrait-thandi",true),
        new Profile(2,"Daniel",32,"Pretoria","Non-denominational","Long-term relationship","Living with purpose, serving others, and loving well.",List.of("Volunteering","Fitness","Music"),"portrait-daniel",false),
        new Profile(3,"Alicia",31,"Sandton","Baptist","Marriage minded","Sunday mornings, meaningful conversations and a grateful heart.",List.of("Reading","Family","Community"),"portrait-alicia",true),
        new Profile(4,"Joshua",34,"Midrand","Methodist","Marriage minded","A little adventure, a lot of grace, and a good laugh.",List.of("Hiking","Guitar","Faith"),"portrait-joshua",true),
        new Profile(5,"Naledi",30,"Centurion","Anglican","Long-term relationship","Rooted in faith, drawn to kindness and good conversation.",List.of("Nature","Reading","Prayer"),"portrait-naledi",false),
        new Profile(6,"Nathan",33,"Johannesburg","Pentecostal","Marriage minded","Pursuing a life of faith, purpose and genuine love.",List.of("Running","Food","Worship"),"portrait-nathan",true)
    );
    private final Map<String,Map<Long,Direction>> decisions = new LinkedHashMap<>();
    private Map<Long,Direction> memberDecisions(String username) {
        return decisions.computeIfAbsent(Objects.requireNonNull(username), key -> new LinkedHashMap<>());
    }
    public synchronized DiscoveryView discover(String username) {
        var swipes = memberDecisions(username);
        List<Profile> remaining = new ArrayList<>(), liked = new ArrayList<>(), matches = new ArrayList<>();
        int passed = 0;
        for (Profile p : PROFILES) {
            Direction decision = swipes.get(p.id());
            if (decision == null) remaining.add(p);
            else if (decision == Direction.PASS) passed++;
            else { liked.add(p); if (p.reciprocalLike()) matches.add(p); }
        }
        return new DiscoveryView(remaining.isEmpty() ? null : remaining.getFirst(), remaining.size(),
            List.copyOf(liked), List.copyOf(matches), passed);
    }
    public synchronized SwipeResult swipe(String username, long profileId, Direction direction) {
        Objects.requireNonNull(direction);
        Profile p = PROFILES.stream().filter(x -> x.id() == profileId).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unknown profile"));
        if (memberDecisions(username).putIfAbsent(profileId, direction) != null)
            return new SwipeResult(Outcome.ALREADY_DECIDED,p);
        return new SwipeResult(direction == Direction.PASS ? Outcome.PASSED
            : p.reciprocalLike() ? Outcome.MATCHED : Outcome.LIKED,p);
    }
    public synchronized void resetPassed(String username) {
        memberDecisions(username).entrySet().removeIf(e -> e.getValue() == Direction.PASS);
    }
}
