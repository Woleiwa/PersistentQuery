package Strategy;

import com.alien.enterpriseRFID.tags.Tag;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

public class TagCounter {
    private HashMap<String, IntervalTag> tags = new HashMap<>();

    private HashMap<String, ArrayList<Integer>> cutoffReadCounts = new HashMap<>();

    private HashSet<String> tagReadAtInterval = new HashSet<>();

    public TagCounter() {}

    public void readTags(Tag[] tags) {
        for (Tag tag : tags) {
            String epc = tag.getTagID();
            if (!this.tags.containsKey(epc)) {
                this.tags.put(epc, new IntervalTag(epc));
            }
            tagReadAtInterval.add(tag.getTagID());
        }
    }

    public HashSet<String> getTagReadAtInterval() {
        return tagReadAtInterval;
    }

    public void refreshBeforeInterval() {
        this.tagReadAtInterval.clear();
        for (IntervalTag tag : this.tags.values()) {
            tag.reset();
        }
    }

    public void initCutoffRead(int cutoffNums){
        for(Map.Entry<String, IntervalTag> entry : this.tags.entrySet()){
            String epc = entry.getKey();
            ArrayList<Integer> readcounts = new ArrayList<>(cutoffNums);
            for (int i = 0; i < cutoffNums; i++) {
                readcounts.add(0);
            }
            cutoffReadCounts.put(epc, readcounts);
        }
    }

    public void intervalRead(Tag[] tags, int interval) {
        for (Tag tag : tags) {
            String epc = tag.getTagID();
            if (!this.tags.containsKey(epc)) {
                this.tags.put(epc, new IntervalTag(epc));
            }
            IntervalTag intervalTag = this.tags.get(epc);
            intervalTag.read(interval);
            tagReadAtInterval.add(tag.getTagID());
        }
    }

    public void cutoffRead(Tag[] tags, int cutoffLevel){
        for(Tag tag : tags){
            String epc = tag.getTagID();
            ArrayList<Integer> readcounts = cutoffReadCounts.get(epc);
            Integer count = readcounts.get(cutoffLevel);
            readcounts.set(cutoffLevel, count + 1);
        }
    }

    public void printTags(){
        for(Map.Entry<String, IntervalTag> entry : this.tags.entrySet()){
            String epc = entry.getKey();
            System.out.println(epc);
        }
    }

    public ArrayList<String> getEpcs(){
        ArrayList<String> epcs = new ArrayList<>();
        for(Map.Entry<String, IntervalTag> entry : this.tags.entrySet()){
            epcs.add(entry.getKey());
        }
        return epcs;
    }

    public void saveToFile(String filePath, int N, int K, int m){


        File tagFile = new File(filePath + "/tags.txt");
        FileWriter tagWriter = null;
        try {
            tagWriter = new FileWriter(tagFile);
            for (Map.Entry<String, IntervalTag> entry : this.tags.entrySet()) {
                String epc = entry.getKey();
                IntervalTag intervalTag = entry.getValue();
                String Interval = "";
                for (Integer i : intervalTag.getIntervals()) {
                    Interval += i + " ";
                }
                tagWriter.write(epc + " ");
                tagWriter.write(Interval + "\n");
            }
            tagWriter.flush();
            tagWriter.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public Integer reachK(int K){
        int num = 0;
        for(Map.Entry<String, IntervalTag> entry : this.tags.entrySet()){
            IntervalTag intervalTag = entry.getValue();
            if (intervalTag.getIntervals().size() == K) {
                num ++;
            }
        }
        return num;
    }
}
