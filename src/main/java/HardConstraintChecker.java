
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;

import models.Schedule;
import models.Slot;



public class HardConstraintChecker{

    /**
     * I think the idea is that we give it all the inputs and that will serve
     * as information to check
     */
    public final int INCREASE_COURSE_COUNT = 1;
    public static final Set<String> POSSIBLE_TIME_SLOT_DAYS = Set.of("MO", "TU", "FR");
    public InputFileParsedData data;
    // A simple way to look up the Slot object via slot key
    private HashMap<String, Slot> lectureSlotMap;
    private HashMap<String, Slot> tutorialSlotMap;

    public HardConstraintChecker(InputFileParsedData data){
        this.data = data;
        this.lectureSlotMap = new HashMap<>();
        this.tutorialSlotMap = new HashMap<>();
        // populating the slot maps for fast look ups
        List<Slot> lecSlots = data.slots.get(InputFileParsedData.LEC);
        if (lecSlots != null) {
            for (Slot s : lecSlots) {
                this.lectureSlotMap.put(s.timeSlot, s);
            }
        }
        List<Slot> tutSlots = data.slots.get(InputFileParsedData.TUT);
        if (tutSlots != null) {
            for (Slot s : tutSlots) {
                this.tutorialSlotMap.put(s.timeSlot, s);
            }
        }
    }

    /**
     * I think the idea is that if we cant check for them, we return true, that way
     * we can use this within the or-tree
     * 
     * isValid class that checks the following hard constraints:
     *  1. checks the capacity lecturemax, tutorialmax, allecturemax, and altutorialmax.
     *     and if alRequired is true for tut or lec, thats when we consider almax
     *  2. check is there isnt a a course that is placed into its unwanted slot
     *  3. check if the course is assign in the partial assigned slot
     *  4. all lec and tut that have 9 prefixed within the number(i.e., LEC 9, LEC 9*)
     *     must be schedules 18:00 and past.
     *  5. No lec can be scheduled on tuesday 11-12pm, this is the department meeting.
     *     - ok so this one nice because we can compare string to check since 
     *       nothing falls between 11-12:30, as in, 10:30-11:30 is not a thing. only on fri
     *       it is.
     *  6. two courses are not compatible 
     *  7. check if lec does not overlap with its own tut/labs
     *  8. 5XX level courses must not be overlapping in time slots
     *  9. cpsc 851 cannot overlap with lec/tut of cpsc 351 and
     *     cpsc 913 cannot overlap any lec/tutorial of cpsc 413
     *  
     */
    public boolean isValid(Schedule schedule){
        // if we fail one of the check, we simply return false,
        // if not we return true
        if(!checkLecAndTutCapacity(schedule)) return false;
        if(!checkPartialAssignments(schedule)) return false;
        if(!checkUnwanted(schedule)) return false;
        if(!isEveningCoursesAssignCorrectly(schedule)) return false;
        if(!isSpecialCourseSlotsAssignCorrectly(schedule)) return false;
        if(!isThereATuesday11AMConflict(schedule)) return false;
        if(!isAllowedCourseOverlap(schedule)) return false;

        return true;
    }
    /**
     * Hard Constraint 1: Capacity check
     * This function simply loops through the schedule and grabs a slot,
     * for that slot, it will increase its count if a lec/tut is put into it.
     * If it reaches the max, we terminate.
     */
    public boolean checkLecAndTutCapacity(Schedule schedule){
        // to keep count of the lec/tut/al 
        HashMap<String, Integer> lectureCount = new HashMap<>();
        HashMap<String, Integer> lectureAlCount = new HashMap<>();
        HashMap<String, Integer> tutorialCount = new HashMap<>();
        HashMap<String, Integer> tutorialCountAlCount = new HashMap<>();

        // loop through the schedule we have and increment count
        // if we reach max, we return false
        for( String lecOrTutId : schedule.assign.keySet()){
            String timeSlot = schedule.assign.get(lecOrTutId);
            // I would assume that if the timeslot does not exist
            // something went wrong
            if(timeSlot == null){
                throw new NullPointerException("Should not happen: for the following lec/tut={"+lecOrTutId+"}, the time slot is null.");
            }
            // we need to check if it is a tutorial or lecture
            if(isLecture(lecOrTutId)){
                Slot slot = lectureSlotMap.get(timeSlot);

                int newLecCountTotal = lectureCount.getOrDefault(timeSlot, 0) + INCREASE_COURSE_COUNT;
                if (newLecCountTotal > slot.max) return false; // we hit the max, hard constraint fails
                lectureCount.put(timeSlot, newLecCountTotal); // else, we increase the count

                // if it is Active learning, then we need to check the count of that too
                if(data.lectures.getOrDefault(lecOrTutId, false)){
                    int newAlTotal = lectureAlCount.getOrDefault(timeSlot, 0) + 1;
                    if (newAlTotal > slot.alMax) return false;
                    lectureAlCount.put(timeSlot, newAlTotal);
                }

            }
            else if (isTutorial(lecOrTutId)) {
                Slot slot = tutorialSlotMap.get(timeSlot);

                int newTutCountTotal = tutorialCount.getOrDefault(timeSlot, 0) + INCREASE_COURSE_COUNT;
                if (newTutCountTotal > slot.max) return false; // we hit the max, hard constraint fails
                tutorialCount.put(timeSlot, newTutCountTotal); // else, we increase the count
                // if it is Active learning, then we need to check the count of that too
                if (data.tutorials.getOrDefault(lecOrTutId, false)) {
                    int newAlTotal = tutorialCountAlCount.getOrDefault(timeSlot, 0) + INCREASE_COURSE_COUNT;
                    if (newAlTotal > slot.alMax) return false;
                    tutorialCountAlCount.put(timeSlot, newAlTotal);
                }
                
            } else {
                throw new IllegalArgumentException("The following course={"+lecOrTutId+"} is not a valid course based on what we parsed.");
            }

            // check for that timeSlot, do we have a current count


        }


        return true;

    }

    /**
     * Hard Constraint 2:
     * 
     * Checking to see if we have partial assignment within the schedule
     */
public boolean checkPartialAssignments(Schedule schedule) {
    for (String courseId : data.partialAssignments.keySet()) {
        String assignedSlot = schedule.assign.get(courseId);

        // This course may not have been placed yet during incremental search.
        if (assignedSlot == null) continue;

        Set<String> requiredSlots = data.partialAssignments.get(courseId);
        if (!requiredSlots.contains(assignedSlot)) {
            return false;
        }
    }
    return true;
}

    public boolean checkAllPartialAssignments(Schedule schedule) {
        for (String courseId : data.partialAssignments.keySet()) {
            if (!schedule.assign.containsKey(courseId)) {
                return false;
            }
        }
        return checkPartialAssignments(schedule);
    }

    /**
     * Hard constraint 3: Unwanted checker
     */
    public boolean checkUnwanted(Schedule schedule) {
        for (String courseId : schedule.assign.keySet()) {
            String timeSlot = schedule.assign.get(courseId);
        
            if (timeSlot == null){
                throw new IllegalArgumentException("checkUnwanted: We cannot have an empty slot for course={"+courseId+"}");
            }
            if (data.unwanted.containsKey(courseId)) {
                if (data.unwanted.get(courseId).contains(timeSlot)) {
                    return false;
                }
            }
        }
        return true;
    }
    /**
     * Hard constraint 4: Lec 9* must be scheduled past 18:00
     */
    public boolean isEveningCoursesAssignCorrectly(Schedule schedule) {
        for (String courseId : schedule.assign.keySet()) {
            String timeSlot = schedule.assign.get(courseId);
            if (timeSlot == null){
                throw new IllegalArgumentException("isEveningCoursesAssignCorrectly: We cannot have an empty slot for course={"+courseId+"}");
            }
            if (courseId.contains("LEC 9")) {
                if (getStartingMinutes(timeSlot) < 18 * 60) { // must be pasted 18:00 according to the spec
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Hard constraint:  If we do move these around, which we should not, ill add 
     * this check to make sure it stays at 18:00
     */
    private boolean isSpecialCourseSlotsAssignCorrectly(Schedule schedule) {
        for (String courseId : schedule.assign.keySet()) {
            String timeSlot = schedule.assign.get(courseId);
            if (timeSlot == null){
                throw new IllegalArgumentException("isSpecialCourseSlotsAssignCorrectly: We cannot have an empty slot for course={"+courseId+"}");
            }
            if (courseId.startsWith("CPSC 851") || courseId.startsWith("CPSC 913")) {
                if (!getDay(timeSlot).equals("TU") || getStartingMinutes(timeSlot) != 18 * 60) { // must be assigned at 18:00
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Hard constraint 5: department meeting at 11am TU
     */
    private boolean isThereATuesday11AMConflict(Schedule schedule) {
        for (String courseId : schedule.assign.keySet()) {
            String timeSlot = schedule.assign.get(courseId);
            if (timeSlot == null){
                throw new IllegalArgumentException("isSpecialCourseSlotsAssignCorrectly: We cannot have an empty slot for course={"+courseId+"}");
            }
            // It is the case, based on the spec, we only care if it is a lec and not a tut
            if (isLecture(courseId)) {
                // since there is no time slot that has an overlap between 11, we are good to just check the start
                if (getDay(timeSlot).equals("TU") && getStartingMinutes(timeSlot) == 11 * 60) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Hard constraint 7-9: Tut/Lec overlap check
     * 
     * IMPORTANT(shenukp1) Nov 28, 2026: It is the case that for all of these checks,
     * if the courses(i.e., tut or lec) we are looking at do not overlap, then, no point
     * of checking the stuff we have to consider below.
     * 
     * [1]We should consider the following:
     *  1. Not compatible courses cannot overlap
     *  2. A lec cannot overlap with its own tut
     *  3. All 500 courses cannot overlap with each other
     *  4. CPSC 851 cannot overlap with CPSC 351, and CPSC 913 with CPSC 413
     * 
     * TODO(shenukp1) Nov 28, 2026: I think for the or-tree we need to overload this
     * function, such that, we know which of the [1] we failed within
     */
    public boolean isAllowedCourseOverlap(Schedule schedule){
        ArrayList<String> assignedCourses = new ArrayList<>(schedule.assign.keySet());
        // loop through the schedule and find 2 courses(i.e. lec or tut),
        // if they do not overlap, we will continue, else we do the checks[1]
        for (int i = 0; i < assignedCourses.size(); i++){ // course A
            String courseA = assignedCourses.get(i);
            String slotA = schedule.assign.get(courseA);
            boolean courseAIsLec = isLecture(courseA);
            if (slotA == null){
                throw new IllegalArgumentException("courseOverlapCheck: our schedule slot is null for courseA={"+courseA+"}. This should not be possible");
            }
            for (int j=i+1; j < assignedCourses.size(); j++){ // course B
                String courseB = assignedCourses.get(j);
                String slotB = schedule.assign.get(courseB);
                boolean courseBIsLec = isLecture(courseB);
                if (slotB == null){
                    throw new IllegalArgumentException("courseOverlapCheck: our schedule slot is null for courseB={"+courseB+"}. This should not be possible");
                }

                // if the courses slots do not overlap, then we do not care about them
                // thus we skip this pairing.
                if(!checkSlotOverlap(slotA, courseAIsLec, slotB, courseBIsLec)){
                    continue;
                } 

                // else we check [1]
                if(isNotCompatible(courseA, courseB)) return false; // not compatible, then we cannot overlap

                // now we check if lec and tut/labs overlap
                if (courseAIsLec && !courseBIsLec && tutorialBelongsToLecture(courseB, courseA)) return false;
                if (courseBIsLec && !courseAIsLec && tutorialBelongsToLecture(courseA, courseB)) return false;

                // then if two courses are 500 level
                if (courseAIsLec && courseBIsLec && is500Level(courseA) && is500Level(courseB)) return false;

                // then [1] point 4
                if(isSpecialBookingConflict(courseA, courseB)) return false;

            }
        }
        return true;
    }

    /**
     * Helper functions
     */
    /**
     * CPSC 851 cannot overlap with CPSC 351, and CPSC 913 with CPSC 413
     */
    private boolean isSpecialBookingConflict(String courseA, String courseB) {
        if (courseA.startsWith("CPSC 851") && courseB.startsWith("CPSC 351")) return true;
        if (courseB.startsWith("CPSC 851") && courseA.startsWith("CPSC 351")) return true;
        if (courseA.startsWith("CPSC 913") && courseB.startsWith("CPSC 413")) return true;
        if (courseB.startsWith("CPSC 913") && courseA.startsWith("CPSC 413")) return true;
        return false;
    }

    /**
     * Check whether courseA slot time overlaps with courseB slot time.
     * Thus, to do this, we need to cover the 24H to minutes and then we can do the
     * following:
     *  startMinCourseA < endMinCourseB and startMinCourseB < endMinCourseA
     * 
     * for example for a overlap case:
     *  startMinCourseA = 10
     *  endMinCourseA = 20
     *  startMinCourseB = 15
     *  endMinCourseB = 25
     *  
     *  -> (startMinCourseA(10) < endMinCourseB(25)) and (startMinCourseB(15) < endMinCourseA(20))
     *  -> (true) and (true) = true overlap
     * 
     * for example for NOT overlap case:
     *  startMinCourseA = 0
     *  endMinCourseA = 10
     *  startMinCourseB = 10
     *  endMinCourseB = 20
     *  
     *  -> (startMinCourseA(0) < endMinCourseB(20)) and (startMinCourseB(10) < endMinCourseA(10))
     *  -> (true) and (false) = false overlap
     *  
     *  
     */
    public boolean checkSlotOverlap(String slotA, boolean courseAIsLec, String slotB, boolean courseBIsLec){
        String dayA = getDay(slotA);
        String dayB = getDay(slotB);
        // if we don't share a day(i.e., MO = MO, but also MO(includes Friday) and FR)
        // then we can skip because we do not care
        if(!dayOverlap(dayA, courseAIsLec, dayB, courseBIsLec)){
            return false;
        }

        // getting the start mins and then adding on the duration. thus, we can check for overlap
        int startMinCourseA = getStartingMinutes(slotA);
        int endMinCourseA = startMinCourseA + getDurationOfCourseInMins(dayA, courseAIsLec);
        int startMinCourseB = getStartingMinutes(slotB);
        int endMinCourseB = startMinCourseB + getDurationOfCourseInMins(dayB, courseBIsLec);

        return startMinCourseA < endMinCourseB && startMinCourseB < endMinCourseA;
    }

    /**
     * if we don't share a day(i.e., MO = MO, but also MO(includes Friday) and FR),
     * then return true
     */
    public boolean dayOverlap(String dayA, boolean courseAIsLec, String dayB, boolean courseBIsLec){
        if (dayA.equals(dayB)) {
            return true;
        }
      
        // MO has mon/wed/fri, thus, we need to check FR is a tutorial. does not matter if it is a lec
        if (courseAIsLec && dayA.equals("MO") && !courseBIsLec && dayB.equals("FR")) {
            return true;
        }
        // same thing but for course B
        if (courseBIsLec && dayB.equals("MO") && !courseAIsLec && dayA.equals("FR")) {
            return true;
        }
        return false;

    }
    /**
     * We need to determine how long lec or tut are based on the 
     * the day it is and if it is a lec or tut
     */
    public int getDurationOfCourseInMins(String day, boolean isLec) {
        // TODO(shenukp1) Nov 28, 2026: a bit of magic numbers but the comments will suffice for now
        if (isLec) {
            if (day.equals("TU")) return 90;  // Lecture TU = 90 mins
            return 60;                        // Lecture MO = 60 mins 
        } else {
            if (day.equals("FR")) return 120; // Tutorial FR = 120 mins
            return 60;                        // Tutorial MO or TU = 60 mins.
        }
    }
    /**
     * A function that gets the day(i.e., MO,TU,FR)
     */
    public String getDay(String slotTime) {
        String[] parts = slotTime.split(",");
        String day = parts[0].strip();
        if(!POSSIBLE_TIME_SLOT_DAYS.contains(day)){
            throw new IllegalArgumentException("getDay: day={"+day+"} is not a valid day.");
        }

        return day;
    }
    /**
     * A function that returns the starting minutes from 0 to the time.
     * This way, we can compare overlap because if a number is greater and between
     * the starting+duration, we can assume that the course assigned is overlapping.
     */
    public int getStartingMinutes(String slotTime) {
        String[] parts = slotTime.split(",");
        String[] hourAndMin = parts[1].strip().split(":");

        int hours = Integer.parseInt(hourAndMin[0].strip());
        int minutes = Integer.parseInt(hourAndMin[1].strip());
        return hours * 60 + minutes;
    }
    
    public boolean isLecture(String courseId) {
        return data.lectures.containsKey(courseId);
    }
    public boolean isTutorial(String courseId) {
        // WARNING(shenukp1) Nov 27, 2026: the input problem spec says we add this
        // when we have certain lec but these are tutorials so we need to
        // check in the tutorial section
        if (courseId.startsWith("CPSC 851") || courseId.startsWith("CPSC 913")) {
            return true;
        }
        return data.tutorials.containsKey(courseId);
    }
    /**
     * simply check if the course is in the notCompatible list and then
     * check if the not compatibility is bidirectional
     */
    public boolean isNotCompatible(String courseA, String courseB) {
        if (data.notCompatible.containsKey(courseA) && data.notCompatible.get(courseA).contains(courseB)) {
            return true;
        }
        if (data.notCompatible.containsKey(courseB) && data.notCompatible.get(courseB).contains(courseA)) {
            return true;
        }
        return false;
    }

    public boolean tutorialBelongsToLecture(String tutId, String lecId) {
        // for example, if a lecture was `CPSC 231 LEC 01`
        // then a tut will start with `CPSC 231 LEC 01 space` -> `"CPSC 231 LEC 01 TUT 02"`
        if (tutId.startsWith(lecId + " ")) {
            return true;
        }
        // this is because SENG does not follow the same grammar. kind of tuff lol
        if (!tutId.contains(" LEC ")) {
            return getCoursePrefix(tutId).equals(getCoursePrefix(lecId));
        }
        return false;
    }
    public String getCoursePrefix(String courseId) {
        String[] parts = courseId.strip().split("\\s+");
        if (parts.length >= 2) {
            String courseName = parts[0] + " " + parts[1]; // i.e., SENG 300
            return courseName;
        }
        return courseId;
    }

    public boolean is500Level(String courseId) {
        // WARNING(shenukp1) Nov 28, 2026: 
        // we want to strip the string for any number of spaces,
        // and unfortunely since we do not have the grammar(i.e., a regex), we will
        // assume that the first part is the course id and the second is the course number
        String[] parts = courseId.strip().split("\\s+");
        if (parts.length >= 2) {
            String courseNumber = parts[1];
            // based on the spec that says 5XX
            return courseNumber.length() == 3 && courseNumber.startsWith("5");
        }
        return false;
    }



}