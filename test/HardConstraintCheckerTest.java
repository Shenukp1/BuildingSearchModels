import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import models.Schedule;

class HardConstraintCheckerTest {

    @TempDir
    Path tempDir;

    
    
    private static final String BASE_INPUT = """
            Name:
            CapacityTest

            Lecture slots:
            MO, 8:00, 2, 0, 1
            MO, 9:00, 2, 0, 1

            Tutorial slots:
            MO, 8:00, 2, 0, 1
            MO, 9:00, 2, 0, 1

            Lectures:
            CPSC 231 LEC 01, false
            CPSC 231 LEC 02, false
            CPSC 233 LEC 01, true
            CPSC 331 LEC 01, true

            Tutorials:
            CPSC 231 LEC 01 TUT 01, false
            CPSC 231 LEC 02 TUT 01, false
            CPSC 233 LEC 01 TUT 01, true
            CPSC 331 LEC 01 TUT 01, true
            """;

    // WARNING(shenukp1) Nov 27, 2026: this is a bit of duplicated code lol
    public Path createTempInputFile(String content) throws IOException {
        Path file = tempDir.resolve("input.txt");
        Files.writeString(file, content);
        return file;
    }
    /**
     * 
     */
    public HardConstraintChecker createChecker(String inputContent) throws IOException {
        Path file = createTempInputFile(inputContent);
        InputFileParser parser = new InputFileParser(file);
        parser.parseInputFile();
        return new HardConstraintChecker(parser.getInputFileParsedData());
    }



    @Test
    void emptyScheduleIsValid() throws IOException {
        HardConstraintChecker checker = createChecker(BASE_INPUT);
        Schedule schedule = new Schedule();

        assertTrue(checker.isValid(schedule));
    }


    /**
     *  Constraint 1: Checking Lecture & Tutorial Capacity
     */
    @Test
    void validWhenWithinLectureAndTutorialCapacity() throws IOException {
        // WARNING(shenukp1) NOv 28, 2026: this test will fail because I am
        // currently saying everything overlaps
        //TODO(shenukp1) Nov 28, 2026: remove this warning once we finished the overlap
        HardConstraintChecker checker = createChecker(BASE_INPUT);
        Schedule schedule = new Schedule();

        // If we add to  MO, 8:00 twice and the BASE_INPUT has max=2, alMax=1
        // for that slot 1 normal + 1 AL is valid
        schedule.assign.put("CPSC 231 LEC 01", "MO, 8:00");
        schedule.assign.put("CPSC 233 LEC 01", "MO, 8:00");

        // MO, 9:00 tutorial slot has max=2, alMax=1, thus 1 normal + 1 AL is valid
        schedule.assign.put("CPSC 231 LEC 02 TUT 01", "MO, 9:00");
        schedule.assign.put("CPSC 331 LEC 01 TUT 01", "MO, 9:00");

        assertTrue(checker.isValid(schedule));
    }

    @Test
    void failsWhenLectureExceedsMax() throws IOException {
        HardConstraintChecker checker = createChecker(BASE_INPUT);
        Schedule schedule = new Schedule();

        // MO, 8:00 lecture slot has max=2, thus 3 lectures should fail
        schedule.assign.put("CPSC 231 LEC 01", "MO, 8:00");
        schedule.assign.put("CPSC 231 LEC 02", "MO, 8:00");
        schedule.assign.put("CPSC 233 LEC 01", "MO, 8:00");

        assertFalse(checker.isValid(schedule));
    }

    @Test
    void failsWhenLectureExceedsAlMax() throws IOException {
        HardConstraintChecker checker = createChecker(BASE_INPUT);
        Schedule schedule = new Schedule();

        // MO, 8:00 lecture slot has max=2, alMax=1, thus 2 AL lectures fails alMax
        schedule.assign.put("CPSC 233 LEC 01", "MO, 8:00");
        schedule.assign.put("CPSC 331 LEC 01", "MO, 8:00");

        assertFalse(checker.isValid(schedule));
    }

    @Test
    void failsWhenTutorialExceedsMax() throws IOException {
        HardConstraintChecker checker = createChecker(BASE_INPUT);
        Schedule schedule = new Schedule();

        // MO, 8:00 tutorial slot has max=2, thus 3 tutorials should fail
        schedule.assign.put("CPSC 231 LEC 01 TUT 01", "MO, 8:00");
        schedule.assign.put("CPSC 231 LEC 02 TUT 01", "MO, 8:00");
        schedule.assign.put("CPSC 233 LEC 01 TUT 01", "MO, 8:00");

        assertFalse(checker.isValid(schedule));
    }

    @Test
    void failsWhenTutorialExceedsAlMax() throws IOException {
        HardConstraintChecker checker = createChecker(BASE_INPUT);
        Schedule schedule = new Schedule();

        // MO, 8:00 tutorial slot has max=2, alMax=1, thus 2 AL tutorials fails alMax
        schedule.assign.put("CPSC 233 LEC 01 TUT 01", "MO, 8:00");
        schedule.assign.put("CPSC 331 LEC 01 TUT 01", "MO, 8:00");

        assertFalse(checker.isValid(schedule));
    }

    @Test
    void throwsForUnknownCourseInSchedule() throws IOException {
        HardConstraintChecker checker = createChecker(BASE_INPUT);
        Schedule schedule = new Schedule();

        schedule.assign.put("CPSC 999 LEC 01", "MO, 8:00");

        assertThrows(IllegalArgumentException.class, () -> checker.isValid(schedule));
    }

    @Test
    void throwsForNullTimeSlotInSchedule() throws IOException {
        // WARNING(shenukp1) Nov 27, 2026: this should not happen.
        HardConstraintChecker checker = createChecker(BASE_INPUT);
        Schedule schedule = new Schedule();

        schedule.assign.put("CPSC 231 LEC 01", null);

        assertThrows(NullPointerException.class, () -> checker.isValid(schedule));
    }

  
    /**
     * //////////////////////////////////////////////
     *  Constraint 2: Partial Assignments
     */

    @Test
    void validWhenPartialAssignmentsMatchRequiredSlots() throws IOException {
        // we just add in addition to the base input to consider the partial assignment header
        HardConstraintChecker checker = createChecker(BASE_INPUT + """
                Partial assignments:
                CPSC 231 LEC 01, MO, 8:00
                CPSC 231 LEC 02 TUT 01, MO, 9:00
                """);
        Schedule schedule = new Schedule();

        schedule.assign.put("CPSC 231 LEC 01", "MO, 8:00");
        schedule.assign.put("CPSC 231 LEC 02 TUT 01", "MO, 9:00");

        assertTrue(checker.isValid(schedule));
    }

    @Test
    void failsWhenPartialAssignmentInWrongSlot() throws IOException {
        HardConstraintChecker checker = createChecker(BASE_INPUT + """
                Partial assignments:
                CPSC 231 LEC 01, MO, 8:00
                """);
        Schedule schedule = new Schedule();

        // requires cpsc 231 in MO, 8:00, but placed in MO, 9:00
        schedule.assign.put("CPSC 231 LEC 01", "MO, 9:00");

        assertFalse(checker.isValid(schedule));
    }

    @Test
    void allowsMissingPartialAssignmentDuringSearchButRejectsItAtCompletion() throws IOException {
        HardConstraintChecker checker = createChecker(BASE_INPUT + """
                Partial assignments:
                CPSC 231 LEC 01, MO, 8:00
                """);
        Schedule schedule = new Schedule();
        schedule.assign.put("CPSC 231 LEC 02", "MO, 8:00");

        assertTrue(checker.isValid(schedule));
        assertFalse(checker.checkAllPartialAssignments(schedule));
    }



    /**
     * //////////////////////////////////////////////
     * Constraint 3: unwanted 
     * Checking if a lec or tut is placed into an unwanted slot
     */
    @Test
    void validWhenCoursesNotInUnwantedSlots() throws IOException {
        HardConstraintChecker checker = createChecker(BASE_INPUT + """
                Unwanted:
                CPSC 231 LEC 01, MO, 8:00
                CPSC 231 LEC 02 TUT 01, MO, 9:00
                """);
        Schedule schedule = new Schedule();

        // if we place them in slots that are not in their unwanted list, thus it should be valid
        schedule.assign.put("CPSC 231 LEC 01", "MO, 9:00");
        schedule.assign.put("CPSC 231 LEC 02 TUT 01", "MO, 8:00");

        assertTrue(checker.isValid(schedule));
    }

    @Test
    void failsWhenLectureInUnwantedSlot() throws IOException {
        HardConstraintChecker checker = createChecker(BASE_INPUT + """
                Unwanted:
                CPSC 231 LEC 01, MO, 8:00
                """);
        Schedule schedule = new Schedule();

        // we put the lec in MO, 8:00 which is unwanted, thus this should fail
        schedule.assign.put("CPSC 231 LEC 01", "MO, 8:00");

        assertFalse(checker.isValid(schedule));
    }

    @Test
    void failsWhenTutorialInUnwantedSlot() throws IOException {
        HardConstraintChecker checker = createChecker(BASE_INPUT + """
                Unwanted:
                CPSC 231 LEC 01 TUT 01, MO, 9:00
                """);
        Schedule schedule = new Schedule();

        // we put the tut in MO, 9:00 which is unwanted, thus this should fail
        schedule.assign.put("CPSC 231 LEC 01 TUT 01", "MO, 9:00");

        assertFalse(checker.isValid(schedule));
    }

    /**
     * //////////////////////////////////////////////
     * Constraint 4: overlap check (no overlap cases)
     * Checking if courses that do not overlap pass isValid
     */
    @Test
    void validWhenCoursesDoNotOverlapSameDay() throws IOException {
        HardConstraintChecker checker = createChecker(BASE_INPUT);
        Schedule schedule = new Schedule();

        // MO, 8:00 is 8:00-9:00 and MO, 9:00 is 9:00-10:00
        // they are back-to-back and do not overlap, thus this should be valid
        schedule.assign.put("CPSC 231 LEC 01", "MO, 8:00");
        schedule.assign.put("CPSC 231 LEC 02", "MO, 9:00");

        assertTrue(checker.isValid(schedule));
    }

    @Test
    void validWhenCoursesDoNotOverlapAcrossDays() throws IOException {
        HardConstraintChecker checker = createChecker("""
                Name:
                NoOverlapAcrossDaysTest

                Lecture slots:
                MO, 8:00, 2, 0, 1
                TU, 8:00, 2, 0, 1

                Tutorial slots:
                FR, 10:00, 2, 0, 1

                Lectures:
                CPSC 231 LEC 01, false
                CPSC 231 LEC 02, false

                Tutorials:
                CPSC 231 LEC 01 TUT 01, false
                """);
        Schedule schedule = new Schedule();

        // `MO, 8:00` (60min duration) and `TU, 8:00` (90 min duration) but they are on different days so there is no overlap
        // `FR, 10:00` (120min duration) shares Friday with `M0, 8:00` but the times do not overlap since Friday starts at
        // thus none of them overlap and this should be valid
        schedule.assign.put("CPSC 231 LEC 01", "MO, 8:00");
        schedule.assign.put("CPSC 231 LEC 02", "TU, 8:00");
        schedule.assign.put("CPSC 231 LEC 01 TUT 01", "FR, 10:00");

        assertTrue(checker.isValid(schedule));
    }

    @Test
    void validWhenNotCompatibleCoursesDoNotOverlap() throws IOException {
        HardConstraintChecker checker = createChecker(BASE_INPUT + """
                Not compatible:
                CPSC 231 LEC 01, CPSC 231 LEC 02
                """);
        Schedule schedule = new Schedule();
        // they are not compatible, but `MO, 8:00` and `MO, 9:00` do not overlap, thus this should be valid
        schedule.assign.put("CPSC 231 LEC 01", "MO, 8:00");
        schedule.assign.put("CPSC 231 LEC 02", "MO, 9:00");
        assertTrue(checker.isValid(schedule));
    }
    @Test
    void failsWhenNotCompatibleCoursesOverlapSameSlot() throws IOException {
        HardConstraintChecker checker = createChecker(BASE_INPUT + """
                Not compatible:
                CPSC 231 LEC 01, CPSC 231 LEC 02
                """);
        Schedule schedule = new Schedule();
        // both are in `MO, 8:00` and they are not compatible, thus this should fail
        schedule.assign.put("CPSC 231 LEC 01", "MO, 8:00");
        schedule.assign.put("CPSC 231 LEC 02", "MO, 8:00");
        assertFalse(checker.isValid(schedule));
    }

    /**
     * Constraint 4: a lec cannot overlap with its own tut
     */
    @Test
    void failsWhenLectureOverlapsWithOwnTutorial() throws IOException {
        HardConstraintChecker checker = createChecker(BASE_INPUT);
        Schedule schedule = new Schedule();

        // both are for CPSC 231 LEC 01 and placed in `MO, 8:00`, thus this should fail
        schedule.assign.put("CPSC 231 LEC 01", "MO, 8:00");
        schedule.assign.put("CPSC 231 LEC 01 TUT 01", "MO, 8:00");

        assertFalse(checker.isValid(schedule));
    }

    @Test
    void failsWhenSengLectureOverlapsWithOwnTutorial() throws IOException {
        HardConstraintChecker checker = createChecker("""
                Name:
                SengOwnTutTest

                Lecture slots:
                MO, 8:00, 2, 0, 1

                Tutorial slots:
                MO, 8:00, 2, 0, 1

                Lectures:
                SENG 300 LEC 01, false

                Tutorials:
                SENG 300 TUT 01, false
                """);
        Schedule schedule = new Schedule();

        // SENG tut does not have `LEC` in its name, so it belongs to SENG 300 LEC 01
        // both are in `MO, 8:00`, thus this should fail
        schedule.assign.put("SENG 300 LEC 01", "MO, 8:00");
        schedule.assign.put("SENG 300 TUT 01", "MO, 8:00");

        assertFalse(checker.isValid(schedule));
    }

    @Test
    void validWhenLectureOverlapsWithDifferentSectionTutorial() throws IOException {
        HardConstraintChecker checker = createChecker(BASE_INPUT);
        Schedule schedule = new Schedule();

        // CPSC 231 LEC 02 TUT 01 belongs to LEC 02, not LEC 01, thus overlapping with LEC 01 is valid
        schedule.assign.put("CPSC 231 LEC 01", "MO, 8:00");
        schedule.assign.put("CPSC 231 LEC 02 TUT 01", "MO, 8:00");

        assertTrue(checker.isValid(schedule));
    }

    /**
     * Constraint 4: 5XX level lectures cannot overlap with each other
     */
    @Test
    void failsWhenTwo500LevelLecturesOverlap() throws IOException {
        HardConstraintChecker checker = createChecker("""
                Name:
                Level500OverlapTest

                Lecture slots:
                MO, 8:00, 2, 0, 1

                Lectures:
                CPSC 501 LEC 01, false
                CPSC 502 LEC 01, false
                """);
        Schedule schedule = new Schedule();

        // both are 500-level lectures in `MO, 8:00`, thus this should fail
        schedule.assign.put("CPSC 501 LEC 01", "MO, 8:00");
        schedule.assign.put("CPSC 502 LEC 01", "MO, 8:00");

        assertFalse(checker.isValid(schedule));
    }

    @Test
    void validWhenTwo500LevelLecturesDoNotOverlap() throws IOException {
        HardConstraintChecker checker = createChecker("""
                Name:
                Level500NoOverlapTest

                Lecture slots:
                MO, 8:00, 2, 0, 1
                MO, 9:00, 2, 0, 1

                Lectures:
                CPSC 501 LEC 01, false
                CPSC 502 LEC 01, false
                """);
        Schedule schedule = new Schedule();

        // both are 500-level lectures, but `MO, 8:00` and `MO, 9:00` do not overlap, thus this should be valid
        schedule.assign.put("CPSC 501 LEC 01", "MO, 8:00");
        schedule.assign.put("CPSC 502 LEC 01", "MO, 9:00");

        assertTrue(checker.isValid(schedule));
    }

    /**
     * Constraint 4.4: CPSC 851 cannot overlap with CPSC 351, and CPSC 913 cannot overlap with CPSC 413
     */
    @Test
    void failsWhenCpsc351OverlapsWithCpsc851() throws IOException {
        HardConstraintChecker checker = createChecker("""
                Name:
                SpecialBooking351OverlapTest

                Lecture slots:
                TU, 17:00, 2, 0, 1

                Tutorial slots:
                TU, 18:00, 2, 0, 1

                Lectures:
                CPSC 351 LEC 01, false
                """);
        Schedule schedule = new Schedule();
        // WARNING(shenukp1) Nov 28, 2026: parser auto adds CPSC 851 as a partial assignment in `TU, 18:00`
        // CPSC 851 length of duration is 60mins, as in from 18 to 19
        // `TU, 17:00` lec is 90 mins, as in 17 to 18:30, so it overlaps with CPSC 851, thus this should fail
        schedule.assign.put("CPSC 851", "TU, 18:00");
        schedule.assign.put("CPSC 351 LEC 01", "TU, 17:00");

        assertFalse(checker.isValid(schedule));
    }

    @Test
    void validWhenCpsc351DoesNotOverlapWithCpsc851() throws IOException {
        HardConstraintChecker checker = createChecker("""
                Name:
                SpecialBooking351ValidTest

                Lecture slots:
                MO, 8:00, 2, 0, 1

                Tutorial slots:
                TU, 18:00, 2, 0, 1

                Lectures:
                CPSC 351 LEC 01, false
                """);
        Schedule schedule = new Schedule();
        
        // CPSC 851 is in `TU, 18:00` and CPSC 351 LEC 01 is in `MO, 8:00`, no overlap, thus this should be valid
        schedule.assign.put("CPSC 851", "TU, 18:00");
        schedule.assign.put("CPSC 351 LEC 01", "MO, 8:00");

        assertTrue(checker.isValid(schedule));
    }

    @Test
    void failsWhenCpsc413TutorialOverlapsWithCpsc913() throws IOException {
        HardConstraintChecker checker = createChecker("""
                Name:
                SpecialBooking413OverlapTest

                Lecture slots:
                MO, 8:00, 2, 0, 1

                Tutorial slots:
                TU, 18:00, 2, 0, 1

                Lectures:
                CPSC 413 LEC 01, false

                Tutorials:
                CPSC 413 LEC 01 TUT 01, false
                """);
        Schedule schedule = new Schedule();
        // WARNING(shenukp1) Nov 28, 2026: parser auto adds CPSC 913 in `TU, 18:00`
        // and CPSC 413 tut is also in `TU, 18:00`, thus this should fail
        schedule.assign.put("CPSC 913", "TU, 18:00");
        schedule.assign.put("CPSC 413 LEC 01", "MO, 8:00");
        schedule.assign.put("CPSC 413 LEC 01 TUT 01", "TU, 18:00");

        assertFalse(checker.isValid(schedule));
    }

    /**
     * Constraint 5: evening courses (LEC 9*) must be scheduled at 18:00 or later
     */
    @Test
    void validWhenEveningCourseScheduledAtOrAfter1800() throws IOException {
        HardConstraintChecker checker = createChecker("""
                Name:
                EveningValidTest

                Lecture slots:
                MO, 18:00, 2, 0, 1

                Tutorial slots:
                MO, 19:00, 2, 0, 1

                Lectures:
                CPSC 231 LEC 90, false

                Tutorials:
                CPSC 231 LEC 90 TUT 01, false
                """);
        Schedule schedule = new Schedule();

        // LEC 90 is at `MO, 18:00` and its tut is at `MO, 19:00` (both 18:00 or later, and no overlap)
        // thus this should be valid
        schedule.assign.put("CPSC 231 LEC 90", "MO, 18:00");
        schedule.assign.put("CPSC 231 LEC 90 TUT 01", "MO, 19:00");

        assertTrue(checker.isValid(schedule));
    }

    @Test
    void failsWhenEveningLectureScheduledBefore1800() throws IOException {
        HardConstraintChecker checker = createChecker("""
                Name:
                EveningLecFailTest

                Lecture slots:
                MO, 17:00, 2, 0, 1

                Lectures:
                CPSC 231 LEC 90, false
                """);
        Schedule schedule = new Schedule();

        // LEC 90 is placed at `MO, 17:00` which is before 18:00, thus this should fail
        schedule.assign.put("CPSC 231 LEC 90", "MO, 17:00");

        assertFalse(checker.isValid(schedule));
    }

    @Test
    void failsWhenEveningTutorialScheduledBefore1800() throws IOException {
        HardConstraintChecker checker = createChecker("""
                Name:
                EveningTutFailTest

                Tutorial slots:
                MO, 17:00, 2, 0, 1

                Tutorials:
                CPSC 231 LEC 90 TUT 01, false
                """);
        Schedule schedule = new Schedule();

        // LEC 90 TUT 01 is placed at `MO, 17:00` which is before 18:00, thus this should fail
        schedule.assign.put("CPSC 231 LEC 90 TUT 01", "MO, 17:00");

        assertFalse(checker.isValid(schedule));
    }

    /**
     * Constraint 6: CPSC 851 and CPSC 913 must stay in TU, 18:00
     */
    @Test
    void validWhenSpecialCoursesAreInTuesday1800() throws IOException {
        HardConstraintChecker checker = createChecker("""
                Name:
                SpecialSlotValidTest

                Tutorial slots:
                TU, 18:00, 2, 0, 1

                Tutorials:
                CPSC 851, false
                CPSC 913, false
                """);
        Schedule schedule = new Schedule();

        // both CPSC 851 and CPSC 913 are in `TU, 18:00`, thus this should be valid
        schedule.assign.put("CPSC 851", "TU, 18:00");
        schedule.assign.put("CPSC 913", "TU, 18:00");

        assertTrue(checker.isValid(schedule));
    }

    @Test
    void failsWhenCpsc851IsNotOnTuesday() throws IOException {
        HardConstraintChecker checker = createChecker("""
                Name:
                SpecialSlotWrongDayTest

                Tutorial slots:
                MO, 18:00, 2, 0, 1

                Tutorials:
                CPSC 851, false
                """);
        Schedule schedule = new Schedule();

        // CPSC 851 is at 18:00, but on MO instead of TU, thus this should fail
        schedule.assign.put("CPSC 851", "MO, 18:00");

        assertFalse(checker.isValid(schedule));
    }

    @Test
    void failsWhenCpsc913IsNotAt1800() throws IOException {
        HardConstraintChecker checker = createChecker("""
                Name:
                SpecialSlotWrongTimeTest

                Tutorial slots:
                TU, 19:00, 2, 0, 1

                Tutorials:
                CPSC 913, false
                """);
        Schedule schedule = new Schedule();

        // CPSC 913 is on TU, but at 19:00 instead of 18:00, thus this should fail
        schedule.assign.put("CPSC 913", "TU, 19:00");

        assertFalse(checker.isValid(schedule));
    }

    /**
     * Constraint 7: no lecture can be scheduled on Tuesday at 11:00 (department meeting)
     */
    @Test
    void failsWhenLectureScheduledOnTuesday1100() throws IOException {
        HardConstraintChecker checker = createChecker("""
                Name:
                Tuesday11AMFailTest

                Lecture slots:
                TU, 11:00, 2, 0, 1

                Lectures:
                CPSC 231 LEC 01, false
                """);
        Schedule schedule = new Schedule();

        // a lecture is placed in `TU, 11:00` which is the department meeting, thus this should fail
        schedule.assign.put("CPSC 231 LEC 01", "TU, 11:00");

        assertFalse(checker.isValid(schedule));
    }

    @Test
    void validWhenTutorialScheduledOnTuesday1100() throws IOException {
        HardConstraintChecker checker = createChecker("""
                Name:
                Tuesday11AMTutValidTest

                Tutorial slots:
                TU, 11:00, 2, 0, 1

                Tutorials:
                CPSC 231 LEC 01 TUT 01, false
                """);
        Schedule schedule = new Schedule();

        // only lectures are blocked at `TU, 11:00`, so a tut here should be valid
        schedule.assign.put("CPSC 231 LEC 01 TUT 01", "TU, 11:00");

        assertTrue(checker.isValid(schedule));
    }

    @Test
    void validWhenLectureScheduledOnMonday1100() throws IOException {
        HardConstraintChecker checker = createChecker("""
                Name:
                Monday11AMLecValidTest

                Lecture slots:
                MO, 11:00, 2, 0, 1

                Lectures:
                CPSC 231 LEC 01, false
                """);
        Schedule schedule = new Schedule();

        // it is at 11:00, but on MO instead of TU, thus this should be valid
        schedule.assign.put("CPSC 231 LEC 01", "MO, 11:00");

        assertTrue(checker.isValid(schedule));
    }
}
