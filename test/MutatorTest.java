import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import models.Schedule;

public class MutatorTest {

    @TempDir
    Path tempDir;

    private static final int SEED = 1234;

    private static final String BASE_INPUT = """
            Name:
            CapacityTest

            Lecture slots:
            MO, 8:00, 2, 0, 1
            MO, 9:00, 2, 0, 1
            MO, 10:00, 2, 0, 1
            MO, 11:00, 2, 0, 1
            MO, 12:00, 2, 0, 1

            Tutorial slots:
            MO, 8:00, 2, 0, 1
            MO, 9:00, 2, 0, 1
            MO, 10:00, 2, 0, 1
            MO, 11:00, 2, 0, 1
            MO, 12:00, 2, 0, 1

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

    private static final String SINGLE_SLOT_INPUT = """
            Name:
            SingleSlotTest

            Lecture slots:
            MO, 8:00, 2, 0, 1

            Tutorial slots:
            MO, 8:00, 2, 0, 1

            Lectures:
            CPSC 231 LEC 01, false

            Tutorials:
            """;

    public Path createTempInputFile(String content) throws IOException {
        Path file = tempDir.resolve("input.txt");
        Files.writeString(file, content);
        return file;
    }

    public HardConstraintChecker createChecker(String inputContent) throws IOException {
        Path file = createTempInputFile(inputContent);
        InputFileParser parser = new InputFileParser(file);
        parser.parseInputFile();
        return new HardConstraintChecker(parser.getInputFileParsedData());
    }

    public InputFileParsedData getData(String inputContent) throws IOException {
        Path file = createTempInputFile(inputContent);
        InputFileParser parser = new InputFileParser(file);
        parser.parseInputFile();
        return parser.getInputFileParsedData();
    }

    private Schedule createValidSchedule() {
    Schedule schedule = new Schedule();
    schedule.assign.put("CPSC 231 LEC 01", "MO, 8:00");
    schedule.assign.put("CPSC 231 LEC 02", "MO, 9:00");
    schedule.assign.put("CPSC 233 LEC 01", "MO, 8:00");
    schedule.assign.put("CPSC 331 LEC 01", "MO, 9:00");

    schedule.assign.put("CPSC 231 LEC 01 TUT 01", "MO, 9:00");
    schedule.assign.put("CPSC 231 LEC 02 TUT 01", "MO, 8:00");
    schedule.assign.put("CPSC 233 LEC 01 TUT 01", "MO, 9:00");
    schedule.assign.put("CPSC 331 LEC 01 TUT 01", "MO, 8:00");
    return schedule;
    }

    @Test
    void mutationCreatesNewValidSchedule() throws IOException {
    HardConstraintChecker checker = createChecker(BASE_INPUT);
    InputFileParsedData data = getData(BASE_INPUT);
    Schedule schedule = createValidSchedule();
    Schedule original = new Schedule(schedule);
    List<String> originalLectureSlots = data.slots.get(InputFileParsedData.LEC)
        .stream().map(slot -> slot.timeSlot).toList();
    List<String> originalTutorialSlots = data.slots.get(InputFileParsedData.TUT)
        .stream().map(slot -> slot.timeSlot).toList();

    Schedule mutated = Mutator.mutate(data, schedule, SEED);

    assertNotNull(mutated);
    assertNotSame(schedule, mutated);
    assertNotEquals(original, mutated);
    assertEquals(original, schedule);
    assertEquals(original.assign.keySet(), mutated.assign.keySet());
    assertEquals(originalLectureSlots, data.slots.get(InputFileParsedData.LEC)
        .stream().map(slot -> slot.timeSlot).toList());
    assertEquals(originalTutorialSlots, data.slots.get(InputFileParsedData.TUT)
        .stream().map(slot -> slot.timeSlot).toList());
    assertTrue(checker.isValid(mutated));
    }

    @Test
    void mutationReturnsNullWhenNoAlternativeSlotExists() throws IOException {
    InputFileParsedData data = getData(SINGLE_SLOT_INPUT);
    Schedule schedule = new Schedule();
    schedule.assign.put("CPSC 231 LEC 01", "MO, 8:00");
    Schedule original = new Schedule(schedule);

    Schedule mutated = Mutator.mutate(data, schedule, SEED);

    assertNull(mutated);
    assertEquals(original, schedule);
    }

    @Test
    void mutationReturnsNullForEmptySchedule() throws IOException {
    InputFileParsedData data = getData(BASE_INPUT);
    Schedule schedule = new Schedule();

    Schedule mutated = Mutator.mutate(data, schedule, SEED);

    assertNull(mutated);
    assertTrue(schedule.assign.isEmpty());
    }

    @Test
    void mutationIsRepeatableWithSameSeed() throws IOException {
    InputFileParsedData firstData = getData(BASE_INPUT);
    InputFileParsedData secondData = getData(BASE_INPUT);
    Schedule firstSchedule = createValidSchedule();
    Schedule secondSchedule = createValidSchedule();

    Schedule firstResult = Mutator.mutate(firstData, firstSchedule, SEED);
    Schedule secondResult = Mutator.mutate(secondData, secondSchedule, SEED);

    assertNotNull(firstResult);
    assertNotNull(secondResult);
    assertEquals(firstResult, secondResult);
    }
}