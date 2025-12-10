package Strategy;

import java.util.ArrayList;

public class IntervalTag {
    private String epc;

    private Integer count;

    private Boolean read;

    private Integer middleCutoff;

    ArrayList<Double> probability;

    ArrayList<Integer> intervals = new ArrayList<>();

    public IntervalTag(String epc) {
        this.epc = epc;
        this.count = 0;
        this.read = false;
    }

    public Boolean isRead() {
        return read;
    }

    public void read(Integer interval) {
        if(!this.read){
            this.read = true;
            this.intervals.add(interval);
        }
    }

    public void reset(){
        this.read = false;
    }

    public Integer getMiddleCutoff() {
        return middleCutoff;
    }

    public void setMiddleCutoff(Integer middleCutoff) {
        this.middleCutoff = middleCutoff;
    }

    public ArrayList<Double> getProbability() {
        return probability;
    }

    public void setProbability(ArrayList<Double> probability) {
        this.probability = probability;
    }

    public ArrayList<Integer> getIntervals() {
        return intervals;
    }
}
