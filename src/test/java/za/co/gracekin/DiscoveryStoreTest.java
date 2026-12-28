package za.co.gracekin;

import org.junit.jupiter.api.Test;
import za.co.gracekin.discovery.DiscoveryStore;
import static org.junit.jupiter.api.Assertions.*;
import static za.co.gracekin.discovery.DiscoveryStore.Direction.*;
import static za.co.gracekin.discovery.DiscoveryStore.Outcome.*;

class DiscoveryStoreTest {
    @Test void passAdvancesAndLikeCanCreateMatch() {
        var store = new DiscoveryStore();
        assertEquals(1L,store.discover("member").current().id());
        assertEquals(MATCHED,store.swipe("member",1,LIKE).outcome());
        assertEquals(PASSED,store.swipe("member",2,PASS).outcome());
        assertEquals(3L,store.discover("member").current().id());
        assertEquals(1,store.discover("member").likes().size());
        assertEquals(1,store.discover("member").matches().size());
    }
    @Test void duplicateAndConflictingSwipesAreIdempotent() {
        var store = new DiscoveryStore();
        assertEquals(LIKED,store.swipe("member",2,LIKE).outcome());
        assertEquals(ALREADY_DECIDED,store.swipe("member",2,PASS).outcome());
        assertEquals(1,store.discover("member").likes().size());
        assertEquals(0,store.discover("member").matches().size());
    }
    @Test void separateMembersHaveSeparateDecisions() {
        var store = new DiscoveryStore();
        store.swipe("a",1,LIKE);
        assertEquals(5,store.discover("a").remaining());
        assertEquals(6,store.discover("b").remaining());
        assertTrue(store.discover("b").likes().isEmpty());
    }
    @Test void resetRestoresPassesButRetainsLikes() {
        var store = new DiscoveryStore();
        store.swipe("member",1,LIKE);
        store.swipe("member",2,PASS);
        store.resetPassed("member");
        assertEquals(2L,store.discover("member").current().id());
        assertEquals(1,store.discover("member").matches().size());
    }
    @Test void queueExhaustsAndUnknownIdIsRejected() {
        var store = new DiscoveryStore();
        assertThrows(IllegalArgumentException.class,()->store.swipe("member",999,LIKE));
        for (long id=1;id<=6;id++) store.swipe("member",id,PASS);
        assertNull(store.discover("member").current());
        assertEquals(0,store.discover("member").remaining());
    }
}
