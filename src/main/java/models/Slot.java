package models;

public class Slot {
    public String timeSlot;
    public int max;
    public int min;
    public int alMax;

    public Slot(String timeSlot, int max, int min, int alMax) {
        this.timeSlot = timeSlot;
        this.max = max;
        this.min = min;
        this.alMax = alMax;
    }

    //lets one deep copy the slot using other slots
    public Slot(Slot other) {
        this.timeSlot = other.timeSlot;
        this.max = other.max;
        this.min = other.min;
        this.alMax = other.alMax;
    }
        
}
