import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import models.Schedule;

public class OrTreeGeneratorTest {
    @TempDir
    Path tempDir;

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



    @Test
    void testGenerateSchedule() throws IOException {
        InputFileParsedData data = getData(BASE_INPUT);

        HardConstraintChecker checker = new HardConstraintChecker(data);
        OrTreeGenerator generator = new OrTreeGenerator(data);

        // To ensure randomization is not hiding errors,
        // run multiple times
        for (int i = 0; i < 30; i++) {
            Schedule schedule = generator.generate(data);
            assertNotNull(schedule);
            assertTrue(checker.isValid(schedule));

            // Every lecture must be assigned
            assertTrue(data.lectures.keySet().stream()
                .allMatch(key -> schedule.assign.containsKey(key)),
                "Not all lectures have been assigned");

            // Every tutorial must be assigned
            assertTrue(data.tutorials.keySet().stream()
                .allMatch(key -> schedule.assign.containsKey(key)),
                "Not all tutorials have been assigned");

            // No unexpected assignments
            assertTrue(schedule.assign.keySet().stream()
                .allMatch(key -> data.lectures.containsKey(key)
                            || data.tutorials.containsKey(key)),
                "Schedule contains unknown lecture/tutorial assignments");

            // Print assignments
            for (String key : schedule.assign.keySet()) {
                String timeSlot = schedule.assign.get(key);
                System.out.println("Assigned " + key + " to " + timeSlot);
            }
        }
    }
}
