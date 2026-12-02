import java.nio.file.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import models.Schedule;
import models.Slot;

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

        Path filepath;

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
        OrTreeGenerator generator = new OrTreeGenerator(parseddata.getInputFileParsedData());
        Schedule slotBeta = generator.generate(parseddata.getInputFileParsedData());
        fmin(slotBeta, wminfilled, wpref, wpair, wsecdiff, penlecturemin, pentutorialmin, pennotpaired, pensection, parseddata.getInputFileParsedData());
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
           Schedule slotChanged1 = Mutator.mutate(parseddata.getInputFileParsedData(),select_random(schedules));

            if (slotChanged1 != null) {
                fmin(slotChanged1, wminfilled, wpref, wpair, wsecdiff, penlecturemin, pentutorialmin, pennotpaired, pensection, parseddata.getInputFileParsedData());
                schedules.add(slotChanged1);
            }
        }
        if(schedules.size()>=2)
        {
           Schedule slotChanged2 = crossover(select_2_random(schedules), parseddata.getInputFileParsedData());

            if (slotChanged2 != null) {
                fmin(slotChanged2, wminfilled, wpref, wpair, wsecdiff, penlecturemin, pentutorialmin, pennotpaired, pensection, parseddata.getInputFileParsedData());
                schedules.add(slotChanged2);
            }
        }
//end- generating slot using mutation and crossover
        
        trim(schedules, maxSchedule);

        condition=true;
    }
//end- setbased search
    }

//start - helper functions

    public static void fmin(Schedule schedule, int wminfilled, int wpref, int wpair, int wsecdiff, int penlecturemin, int pentutorialmin, int pennotpaired, int pensection, InputFileParsedData data){
    schedule.evalScore =
          evalMinfilled(schedule, penlecturemin, pentutorialmin, data) * wminfilled
        + evalPref(schedule, data) * wpref
        + evalPair(schedule, pennotpaired, data) * wpair
        + evalSecdiff(schedule, pensection, data) * wsecdiff;
    }

    public static int evalMinfilled(
        Schedule schedule,
        int penlecturemin,
        int pentutorialmin,
        InputFileParsedData data
    ) {
        int penalty = 0;
            int missingLectures = 0;
            int missingTutorials = 0;

        // TODO: Calculate missing lectures and tutorials
        // Example:
        
        HashMap < String, ArrayList<Integer> > countedSchedule = new HashMap<>();

        for (Map.Entry<String, String> entry : schedule.assign.entrySet()) {
            String course = entry.getKey();
            String slottime = entry.getValue();

            //creating a structure to contain {slot : [lecture, tutorial]}
            if(countedSchedule.containsKey(slottime)){
                if(course.contains("TUT") || course.contains("LAB")){
                            countedSchedule.get(slottime).set(0, countedSchedule.get(slottime).get(1) + 1);
                }else{
                            countedSchedule.get(slottime).set(0, countedSchedule.get(slottime).get(0) + 1);
                }
            }
            else{
                //initialize if the key does not exist
                if(course.contains("TUT") || course.contains("LAB")){
                    countedSchedule.put(slottime, new ArrayList<>(Arrays.asList(0,1)));
                }else{
                    countedSchedule.put(slottime, new ArrayList<>(Arrays.asList(1,0)));
                }
            }
        }

        // slots = {lec/tut : list of slot}
        for (Slot lec : data.slots.get("lec")) {
            if(countedSchedule.containsKey(lec.timeSlot)){
                    missingLectures += lec.min - countedSchedule.get(lec.timeSlot).get(0);
            }else{
                missingLectures += lec.min;
            }
        }

        for (Slot tut : data.slots.get("tut")) {
            if(countedSchedule.containsKey(tut.timeSlot)){
                    missingTutorials += tut.min - countedSchedule.get(tut.timeSlot).get(1);
            }else{
                    missingTutorials += tut.min;
            }
        }

        penalty += missingLectures * penlecturemin;
        penalty += missingTutorials * pentutorialmin;

        return penalty;
    }

    public static int evalPref(
        Schedule schedule,
        InputFileParsedData data) {
        int penalty = 0;

        // TODO: Calculate preference violations
        // Use preference values from the input file.

        return penalty;
    }

    public static int evalPair(
        Schedule schedule,
        int pennotpaired,
        InputFileParsedData data
    ) {
        int penalty = 0;
        int unfulfilledPairs = 0;

        // TODO: Calculate the number of unfulfilled pairs
        // pairs = {lec or tut : set of lecture or tutorials paired to it}
        // get slot for the lec or tut
        // find if corresponding lecture or tutorial for it exist in the same slot
        for (String key : data.pairs.keySet()) {
            Set<String> values = data.pairs.get(key);
            String timeSlot = schedule.assign.get(key);

                for(String course : values){
                    if(schedule.assign.get(course).equals(timeSlot)){
                        unfulfilledPairs += 1;
                    }
                }
            }

        penalty += unfulfilledPairs * pennotpaired;

        return penalty;
    }

    public static int evalSecdiff(
        Schedule schedule,
        int pensection,
        InputFileParsedData data
    ) {
        int penalty = 0;
        // get set from hashset
        Set<String> unsorted = schedule.assign.keySet();
        // sort alphabetically so that c1 Lec01 is adjacent to c1 Lec02 if it exists
        List<String> sorted = unsorted.stream().sorted().toList();
        String curLecSec = "What is love";
        List<String> curLecDT = new ArrayList<>();
        String cKey;
        String lID;
        String lDT;
        for(int i=0; i<sorted.size();i++){
            cKey = sorted.get(i);
            // for CPSC 433 LEC 01 this is CPSC 433 LEC , then tutorials would be
            lID = cKey.substring(0, cKey.lastIndexOf(" "));
            // ignore tutorials entirely
            if(lID.endsWith("TUT") || lID.endsWith("LAB")){
                continue;
            }
            // if same course as previous lec
            if(lID.equals(curLecSec)){
                // get time slot
                lDT = schedule.assign.get(cKey);
                // is that time slot in use by prev lec
                if(curLecDT.contains(lDT)){
                    penalty += pensection;
                }
                // it is now
                else{
                    curLecDT.add(lDT);
                }
            } // lecture but not same as previous lecture
            else{
                curLecSec = lID;
                curLecDT.clear();
            }
        }

        // find all 

        return penalty;
    }

    public static void trim(HashSet<Schedule>schedules, int maxSchedule){
        while(schedules.size()<maxSchedule){
            int max = -1;
            Schedule aSchedule = null;
            for(Schedule schedule: schedules){
                if(schedule.evalScore>max){
                    max = schedule.evalScore;
                    aSchedule = schedule;
                }
            }
            schedules.remove(aSchedule);
        }
    }

    public static Schedule select_random(HashSet<Schedule> schedules) {
    if (schedules.isEmpty()) {
        return null;
    }

    List<Schedule> scheduleList = new ArrayList<>(schedules);
    Random random = new Random();
    return scheduleList.get(random.nextInt(scheduleList.size()));
    }
    
    public static List<Schedule> select_2_random(HashSet<Schedule> schedules) {
        if (schedules.size() < 2) {
            return null;
        }

        List<Schedule> scheduleList = new ArrayList<>(schedules);
        Random random = new Random();

        Collections.shuffle(scheduleList, random);

        return scheduleList.subList(0, 2);
    }

    public static Schedule crossover(List<Schedule> parents, InputFileParsedData data) {
        if (parents == null || parents.size() != 2) {
            return null;
        }

        Random random = new Random();
        HardConstraintChecker validator = new HardConstraintChecker(data);

        Schedule parent1 = new Schedule(parents.get(0));
        Schedule parent2 = new Schedule(parents.get(1));
        Schedule child = new Schedule();

        ArrayList<String> visitedCourse = new ArrayList<>();

    //run until there are no lectures or tutorials left to assign
        while (!parent1.assign.isEmpty() || !parent2.assign.isEmpty()) {

        //?-randomly choose a valid lecture or tutorial from either parents
            Schedule selectedParent = random.nextBoolean() ? parent1 : parent2;
            if (selectedParent.assign.isEmpty()) {//just in case, could delete
                selectedParent = (selectedParent == parent1) ? parent2 : parent1;
            }
            List<String> courses = new ArrayList<>(selectedParent.assign.keySet());
            String course = courses.get(random.nextInt(courses.size()));
            String slot = selectedParent.assign.get(course);
        //--Finished randomly choosing course


        // Test adding the assignment
            Schedule trial = new Schedule(child);
            trial.assign.put(course, slot);

            if (!validator.isValid(trial)) {
                trial.assign.remove(course, slot);
                selectedParent = (selectedParent == parent1) ? parent2 : parent1;
                slot=selectedParent.assign.get(course);
                trial.assign.put(course, slot);

                if (!validator.isValid(trial)){
                    visitedCourse.add(course);
                    parent1.assign.remove(course);
                    parent2.assign.remove(course);
                    continue;
                }
            }
            
            if(!trial.equals(parent1)&&!trial.equals(parent2)){

                // Add to child
                child.assign.put(course, slot);

                // Remove from BOTH parents
                parent1.assign.remove(course);
                parent2.assign.remove(course);
            }
        }

        //insert the courses that failed assignment from both parents into random spot
        while (!visitedCourse.isEmpty()) {

            // Randomly select a course that failed crossover
            int courseIndex = random.nextInt(visitedCourse.size());
            String course = visitedCourse.get(courseIndex);

            // Get available slots for this course
            List<Slot> availableSlots;

            if (data.lectures.containsKey(course)) {
                availableSlots = new ArrayList<>(
                    data.slots.get(InputFileParsedData.LEC)
                );
            } else {
                availableSlots = new ArrayList<>(
                    data.slots.get(InputFileParsedData.TUT)
                );
            }

            // Randomize slot selection
            Collections.shuffle(availableSlots, random);

            boolean assigned = false;

            for (Slot slot : availableSlots) {

                String timeSlot = slot.timeSlot;

                // Test assignment
                Schedule trial = new Schedule(child);
                trial.assign.put(course, timeSlot);

                if (validator.isValid(trial)) {

                    // Valid assignment
                    child.assign.put(course, timeSlot);
                    assigned = true;
                    break;
                }
            }

            // Remove course from visited list whether assigned or not
            visitedCourse.remove(courseIndex);

            if (!assigned) {
                System.out.println("Could not assign: " + course);
                return null;
            }
        }

        return child;
    }
}