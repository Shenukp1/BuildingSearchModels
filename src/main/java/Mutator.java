import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Collections;
import models.*;



public class Mutator {
    public static Schedule mutate(Schedule schedule, int seed) {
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
        
        List<String> slots = getSlots(schedule, seed); // TODO: Get a list of all the slots in a random order
        Collections.shuffle(slots, randomSeed);

        // HardConstraintChecker validator = new HardConstraintChecker();
        // sOriginal = getValue k

        for (String k : keys) {
            for(String s : slots) {
                // Move k into slot s
                if (true) { //(validator.isValid(s) && s != sOrginal) {
                    return schedule;
                }
            }
            // Move k back to sOrginial
        }
        return null;
    }

    public static List<String> getSlots(Schedule schedule, int seed) { // TODO: List<String> or List<Slots>?
        return new ArrayList<>(null);
    }
}
