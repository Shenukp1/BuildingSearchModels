import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import models.Schedule;

class SetBasedSearchTest {

    @Test
    void trimReturnsEmptyScheduleWhenThereAreNoCandidates() {
        Schedule result = SetBasedSearch.trim(new HashSet<>(), 0);

        assertTrue(result.assign.isEmpty());
        assertEquals(0, result.evalScore);
    }
}
