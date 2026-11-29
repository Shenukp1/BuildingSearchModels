import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Collections;
import models.*;



public class Mutator {
    // Overload for mutate if you don't want to include a seed
    public static Schedule mutate(InputFileParsedData data, Schedule schedule) {
        return mutate(data, schedule, 0);
    }

    public static Schedule mutate(InputFileParsedData data, Schedule schedule, int seed) {
        // Choose a random class or tutorial using seed number for testability and repeatability

        // Find all the slots it could be moved to
        // If there are valid moves:
            // Randomly choose one of those slots
            // Move it to that slot
        // If there are no valid moves:
            // Go to the next lecture/tutorial and try again
            // If there are no legal mutations for any lecture/tutorial return null


        // Randomly order the lectures/tutorials so we have a random order to try to mutate them 
        Random randomSeed = new Random(seed);
        List<String> keys = new ArrayList<>(schedule.assign.keySet());
        Collections.shuffle(keys, randomSeed);

        HardConstraintChecker validator = new HardConstraintChecker(data);

        for (String k : keys) {
            String sOriginal =  schedule.assign.get(k);
            List<Slot> availableSlots;
            if (data.lectures.containsKey(k)) {
                availableSlots = data.slots.get(InputFileParsedData.LEC);
            } else {
                availableSlots = data.slots.get(InputFileParsedData.TUT);
            }
            Collections.shuffle(availableSlots, randomSeed);


            for (Slot slot : availableSlots) {
                String s = slot.timeSlot;
                schedule.assign.put(k, s);
                if (validator.isValid(schedule) && !s.equals(sOriginal)) {
                    return schedule;
                }
            }
            schedule.assign.put(k, sOriginal);
        }
        return null;
    }
}
