import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CLIParserTest {

    @TempDir
    Path tempDir;

    @Test
    void parsesValidArgs() {
        String[] args = {"input.txt", "0", "1", "2", "3", "4", "5", "6", "7"};
        CLIParser parser = new CLIParser(args);
        assertEquals(Path.of("input.txt"), parser.getFile());
        assertEquals(0, parser.getWMinFilled());
        assertEquals(1, parser.getWPref());
        assertEquals(2, parser.getWPair());
        assertEquals(3, parser.getWSecDiff());
        assertEquals(4, parser.getPenLectureMin());
        assertEquals(5, parser.getPenTutorialMin());
        assertEquals(6, parser.getPenNotPaired());
        assertEquals(7, parser.getPenSection());
    }

    @Test
    void rejectsTooFewArgs() {
        // see <https://docs.junit.org/6.1.3/writing-tests/exception-handling.html> how to test exceptions
        String[] args = {"input.txt", "1", "2", "3"};
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> { new CLIParser(args); });
        assertTrue(e.getMessage().contains("Usage: java CPSC433F25Main "));
    }

    @Test
    void rejectsTooManyArgs() {
        String[] args = {"input.txt", "1", "2", "3", "4", "5", "6", "7", "8", "9"};
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> new CLIParser(args));
        assertTrue(e.getMessage().contains("Usage: java CPSC433F25Main "));
    }

    @Test
    void rejectsNegativeInt() {
        String[] args = {"input.txt", "1", "2", "-3", "4", "5", "6", "7", "8"};

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> new CLIParser(args));
        assertTrue(e.getMessage().contains("Wpair"));
        assertTrue(e.getMessage().contains("non-negative"));
    }

    @Test
    void rejectsNonInteger() {
        String[] args = {"input.txt", "1", "abc", "3", "4", "5", "6", "7", "8"};

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> new CLIParser(args));
        assertTrue(e.getMessage().contains("Wpref"));
        assertTrue(e.getMessage().contains("must be an integer"));
    }

    @Test
    void rejectsBlankFilename() {
        String[] args = {"", "1", "2", "3", "4", "5", "6", "7", "8"};
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> new CLIParser(args));
        assertTrue(e.getMessage().contains("Filename/Path is either"));
    }

    @Test
    void mainRejectsNegativeWeightsAndPenalties() throws IOException {
        Path emptyInput = tempDir.resolve("empty-input.txt");
        Files.writeString(emptyInput, """
                Name:
                Empty
                Lecture slots:
                Tutorial slots:
                Lectures:
                Tutorials:
                Not compatible:
                Unwanted:
                Preferences:
                Pair:
                Partial assignments:
                """);

        assertAll(
            () -> assertMainRejectsNegativeArgument(emptyInput.toString(), 1),
            () -> assertMainRejectsNegativeArgument(emptyInput.toString(), 8)
        );
    }

    private void assertMainRejectsNegativeArgument(String filename, int argumentIndex) {
        String[] args = {filename, "0", "0", "0", "0", "0", "0", "0", "0"};
        args[argumentIndex] = "-1";

        ByteArrayOutputStream stdout = new ByteArrayOutputStream();
        ByteArrayOutputStream stderr = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        PrintStream originalErr = System.err;
        try (PrintStream capturedOut = new PrintStream(stdout);
             PrintStream capturedErr = new PrintStream(stderr)) {
            System.setOut(capturedOut);
            System.setErr(capturedErr);
            SetBasedSearch.main(args);
        } finally {
            System.setOut(originalOut);
            System.setErr(originalErr);
        }

        assertTrue(
            stderr.toString(StandardCharsets.UTF_8).contains("non-negative"),
            "Argument " + argumentIndex + " should be rejected when negative"
        );
        assertFalse(stdout.toString(StandardCharsets.UTF_8).contains("Eval-value"));
    }
}
