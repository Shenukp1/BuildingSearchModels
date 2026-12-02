import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import models.Slot;
import models.Schedule;
import models.Preference;

class SetBasedSearchTest {

    @Test
    void trimReturnsEmptyScheduleWhenThereAreNoCandidates() {
        Schedule result = SetBasedSearch.trim(new HashSet<>(), 0);

        assertTrue(result.assign.isEmpty());
        assertEquals(0, result.evalScore);
    }

    @Test
    void crossoverTerminatesWhenParentsDifferOnlyByOneCourse() {
        InputFileParsedData data = new InputFileParsedData();
        String course = "CPSC 231 LEC 01";
        data.lectures.put(course, false);
        data.slots.get(InputFileParsedData.LEC).add(new Slot("MO, 8:00", 1, 0, 0));
        data.slots.get(InputFileParsedData.LEC).add(new Slot("MO, 9:00", 1, 0, 0));

        Schedule parent1 = new Schedule();
        parent1.assign.put(course, "MO, 8:00");
        Schedule parent2 = new Schedule();
        parent2.assign.put(course, "MO, 9:00");

        Schedule child = assertTimeoutPreemptively(
            Duration.ofSeconds(1),
            () -> SetBasedSearch.crossover(List.of(parent1, parent2), data)
        );

        assertNotNull(child);
        assertEquals(1, child.assign.size());
        assertTrue(Set.of("MO, 8:00", "MO, 9:00").contains(child.assign.get(course)));
    }

    @Test
    void preferencePenaltySumsEveryUnmatchedPreference() {
        InputFileParsedData data = new InputFileParsedData();
        String course = "CPSC 231 LEC 01";
        data.preferences.add(new Preference(course, "TU, 9:30", 4));
        data.preferences.add(new Preference(course, "FR, 10:00", 7));
        data.preferences.add(new Preference(course, "MO, 8:00", 3));

        Schedule schedule = new Schedule();
        schedule.assign.put(course, "MO, 8:00");

        assertEquals(11, SetBasedSearch.evalPref(schedule, data));
    }

    @Test
    void preferencePenaltyDoesNotRepeatForOtherCoursesPreferences() {
        InputFileParsedData data = new InputFileParsedData();
        String firstCourse = "CPSC 231 LEC 01";
        String secondCourse = "CPSC 233 LEC 01";
        data.preferences.add(new Preference(firstCourse, "TU, 9:30", 4));
        data.preferences.add(new Preference(secondCourse, "FR, 10:00", 13));
        data.preferences.add(new Preference(firstCourse, "TU, 10:30", 7));

        Schedule schedule = new Schedule();
        schedule.assign.put(firstCourse, "MO, 8:00");
        schedule.assign.put(secondCourse, "MO, 9:00");

        assertEquals(24, SetBasedSearch.evalPref(schedule, data));
    }

    @Test
    void sectionPenaltyCountsEveryPairSharingASlot() {
        InputFileParsedData data = new InputFileParsedData();
        Schedule schedule = new Schedule();
        for (int section = 1; section <= 4; section++) {
            String course = "CPSC 231 LEC 0" + section;
            data.lectures.put(course, false);
            schedule.assign.put(course, "MO, 8:00");
        }

        assertEquals(18, SetBasedSearch.evalSecdiff(schedule, 3, data));
    }

    @Test
    void sectionPenaltiesAccumulateAcrossDifferentCourses() {
        InputFileParsedData data = new InputFileParsedData();
        Schedule schedule = new Schedule();
        for (String course : List.of(
            "CPSC 231 LEC 01",
            "CPSC 231 LEC 02",
            "CPSC 233 LEC 01",
            "CPSC 233 LEC 02"
        )) {
            data.lectures.put(course, false);
            schedule.assign.put(course, "MO, 8:00");
        }

        assertEquals(6, SetBasedSearch.evalSecdiff(schedule, 3, data));
    }

    @Test
    void reversedDuplicatePairIsPenalizedOnlyOnce() {
        InputFileParsedData data = new InputFileParsedData();
        String first = "CPSC 231 LEC 01";
        String second = "CPSC 231 LEC 02";
        data.pairs.put(first, Set.of(second));
        data.pairs.put(second, Set.of(first));

        Schedule schedule = new Schedule();
        schedule.assign.put(first, "MO, 8:00");
        schedule.assign.put(second, "TU, 9:30");

        assertEquals(5, SetBasedSearch.evalPair(schedule, 5, data));
    }

    @Test
    void singleUnfulfilledPairEntryReceivesItsPenalty() {
        InputFileParsedData data = new InputFileParsedData();
        String first = "CPSC 231 LEC 01";
        String second = "CPSC 231 LEC 02";
        data.pairs.put(first, Set.of(second));

        Schedule schedule = new Schedule();
        schedule.assign.put(first, "MO, 8:00");
        schedule.assign.put(second, "TU, 9:30");

        assertEquals(5, SetBasedSearch.evalPair(schedule, 5, data));
    }
}
