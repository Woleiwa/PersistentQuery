package Strategy;

import com.alien.enterpriseRFID.tags.Tag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class TagCounter {
    private HashMap<String, IntervalTag> tags = new HashMap<>();

    private HashMap<String, ArrayList<Integer>> cutoffReadCounts = new HashMap<>();

    public TagCounter() {}

    public void readTags(Tag[] tags) {
        for (Tag tag : tags) {
            String epc = tag.getTagID();
            if (!this.tags.containsKey(epc)) {
                this.tags.put(epc, new IntervalTag(epc));
            }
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
}
