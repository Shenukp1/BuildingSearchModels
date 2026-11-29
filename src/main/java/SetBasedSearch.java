import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.ArrayList;
import java.nio.file.*;
import java.util.Random;
import models.Schedule;

/**
 * IMPORTANT(shenukp1) Nov 23, 2026:
 * The overarching goal is to satisfy all the soft/hard constraints to build
 * a schedule, not for a singular student, but for the people who need to place 
 * classes(i.e., whether that be tut or lec, etc..) into time slots.
 * 
 * The SetBased Search has compoents:
 * file parsing
 * or_tree
 * generating slot using mutation and crossover
 * setbased search
 * 
 * Sections marked by 'start-' and 'end-'
 */

//TODO(shenukp1) Nov 28, 2026: Is there a case that we can reach unsolvable for 
// a certain input for a setbased search, if so, how can we handle that?
public class SetBasedSearch {

    public SetBasedSearch() {
        System.out.println("hello world");
    }

    public static void main(String[] args) {

//start- file parsing

        // Checking if cmd args are correct length
        if (args.length != 9) {
            System.err.println("Error: Expected 9 arguments.");
            System.err.println(
                "Usage: java CPSC433F25Main filename wminfilled wpref wpair wsecdiff penlecturemin pentutorialmin pennotpaired pensection"
            );
            return;
        }
        
        String filename = args[0];


        int wminfilled, wpref, wpair, wsecdiff;

        int penlecturemin, pentutorialmin, pennotpaired, pensection;

        try {
            wminfilled = Integer.parseInt(args[1]);
            wpref = Integer.parseInt(args[2]);
            wpair = Integer.parseInt(args[3]);
            wsecdiff = Integer.parseInt(args[4]);

            penlecturemin = Integer.parseInt(args[5]);
            pentutorialmin = Integer.parseInt(args[6]);
            pennotpaired = Integer.parseInt(args[7]);
            pensection = Integer.parseInt(args[8]);

        } catch (NumberFormatException e) {
            System.err.println("Error: All weights and penalties must be valid integers.");
            return;
        }

        Path filepath = Paths.get(filename);

        // checking if file path is correct
        try {
            filepath = Paths.get(args[0]);

            if (!Files.exists(filepath)) {
                System.err.println("Error: File does not exist: " + filepath);
                return;
            }

            if (!Files.isRegularFile(filepath)) {
                System.err.println("Error: Path is not a regular file.");
                return;
            }

            if (!Files.isReadable(filepath)) {
                System.err.println("Error: File is not readable.");
                return;
            }

        } catch (InvalidPathException e) {
            System.err.println("Error: Invalid file path.");
            return;
        }

        //Contains lectures, tutorials, notCompatible, unwanted, partialAssignments, preAssigned, pairs, preferences
        //contains lectures and tutorial as <course ID, Alrequired>
        //contained as <lecture|tutorial, set(slots)>
        //except preferences that is an arraylist of tuples (course, slot)
        InputFileParser parseddata = new InputFileParser(filepath);

//end- file parsing

//start- or_tree
    //create a list of slots
        Schedule slotPrime = new Schedule(); //mock schedule class to demonstrate the position of schedule
        Schedule slotBeta = or_tree(slotPrime);
//end- or_tree


//place to keep all the schedules
int maxSchedule = 1000;
HashSet <Schedule> schedules = new HashSet<>();

schedules.add(slotBeta);

//start- setbased search
    boolean condition = false;
    while (!condition) { 
//start- generating slot using mutation and crossover

        if(!schedules.isEmpty()){
           Schedule slotChanged1 = Mutator.mutate(select_random(schedules));

            if (slotChanged1 != null) {
                fmin(slotChanged1);
                schedules.add(slotChanged1);
            }
        }
        if(schedules.size()>=2)
        {
           Schedule slotChanged2 = Crossover.crossover(select_2_random(schedules));

            if (slotChanged2 != null) {
                fmin(slotChanged2);
                schedules.add(slotChanged2);
            }
        }
//end- generating slot using mutation and crossover
        
        trim(schedules, maxSchedule);

        condition=true;
    }
//end- setbased search
    }

    public static Schedule select_random(HashSet<Schedule> schedules) {
    if (schedules.isEmpty()) {
        return null;
    }

    List<Schedule> scheduleList = new ArrayList<>(schedules);
    Random random = new Random();
    return scheduleList.get(random.nextInt(scheduleList.size()));
    }


}