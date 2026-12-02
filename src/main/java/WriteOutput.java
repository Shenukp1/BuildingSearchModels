import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import models.Schedule;


public class WriteOutput {
    // WriteOutput <big schedule set in set based> <output file name>
    public WriteOutput(HashSet<Schedule> schmap, String outfile) {
        
        Iterator<Schedule> iterr = schmap.iterator();
        Schedule bSchedule = iterr.next();
        int eScore = bSchedule.evalScore;

        while(iterr.hasNext()){
            Schedule nsch = iterr.next();
            if(nsch.evalScore< eScore){
                eScore = nsch.evalScore;
                bSchedule = nsch;
            }
        }
        // get the set
        Set<String> unsorted = bSchedule.assign.keySet();
        // sort alphabetically which should give the desired order of Lec1 > Lec1 Tut1 > Lec2 etc
        List<String> sortedList = unsorted.stream().sorted().toList();

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(outfile, false))) {
            // start with eval score
            writer.write("Eval-Value: %d".formatted(eScore));
            writer.newLine();
            for (String key : sortedList) {
                // each row in alphabetical order
                String timeSlot = bSchedule.assign.get(key);
                writer.write("%-24s : %s".formatted(key,timeSlot));
                writer.newLine();
            }
            writer.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    
    
}
