import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

import models.Schedule;

class ScheduleTest {

    @Test
    void toStringKeepsEachLectureBeforeItsTutorialsAndNextSection() {
        Schedule schedule = new Schedule();
        schedule.assign.put("CPSC 231 LEC 01", "MO, 8:00");
        schedule.assign.put("CPSC 231 LEC 01 TUT 01", "TU, 9:30");
        schedule.assign.put("CPSC 231 LEC 02", "MO, 9:00");
        schedule.assign.put("CPSC 231 LEC 02 TUT 02", "TU, 10:30");
        schedule.assign.put("DATA 201 LEC 01", "TU, 8:00");

        List<String> courseOrder = schedule.toString().lines()
            .skip(1)
            .map(line -> line.substring(0, line.indexOf(" : ")).strip())
            .toList();

        assertEquals(List.of(
            "CPSC 231 LEC 01",
            "CPSC 231 LEC 01 TUT 01",
            "CPSC 231 LEC 02",
            "CPSC 231 LEC 02 TUT 02",
            "DATA 201 LEC 01"
        ), courseOrder);
    }
}
