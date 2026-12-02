import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Collections;
import models.*;

/**
 * Attempts to mutate a schedule by moving one assigned course to a different 
 * time slot while keeping the schedule valid under the hard constraints.
 * 
 * NOTE: May return null on an input if there are not valid mutations
 * 
 * Written by Nico MacDonald on Nov 27 2026 for CPSC 433 final project
 */
public class Mutator {
    /**
     * Attempts a mutation using the default random seed of 1234.
     *
     * @param data Course and time-slot data
     * @param schedule Schedule to attempt muation on
     * @return The mutated schedule, or null if no valid move is available
     */
    public static Schedule mutate(InputFileParsedData data, Schedule schedule) {
        return mutate(data, schedule, 1234);
    }

    /**
     * Checks if each course can move to each slot it isn't in. Order of courses and slots is
     * randomized to give each course a radom but equal opportunity to occur.
     *
     * @param data Course and time-slot data
     * @param schedule Schedule to attempt muation on
     * @param seed Seed used to determine the order in which courses and slots are tried
     * @return The mutated schedule, or null if no valid move is available
     */
    public static Schedule mutate(InputFileParsedData data, Schedule schedule, int seed) {

        Random randomSeed = new Random(seed);
        List<String> keys = new ArrayList<>(schedule.assign.keySet());
        Collections.shuffle(keys, randomSeed);

        HardConstraintChecker validator = new HardConstraintChecker(data);
        Schedule candidate = new Schedule(schedule);

        for (String k : keys) {
            String sOriginal = schedule.assign.get(k);
            List<Slot> availableSlots;
            if (data.lectures.containsKey(k)) {
                availableSlots = new ArrayList<>(data.slots.get(InputFileParsedData.LEC));
            } else {
                availableSlots = new ArrayList<>(data.slots.get(InputFileParsedData.TUT));
            }
            Collections.shuffle(availableSlots, randomSeed);


            for (Slot slot : availableSlots) {
                String s = slot.timeSlot;
                candidate.assign.put(k, s);
                if (validator.isValid(candidate) && !s.equals(sOriginal)) {
                    return candidate;
                }
            }
            candidate.assign.put(k, sOriginal);
        }
        return null;
    }
}
