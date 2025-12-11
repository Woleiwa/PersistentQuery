package Strategy;

import com.alien.enterpriseRFID.reader.*;
import com.alien.enterpriseRFID.tags.Tag;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ReaderOperation {
    private AlienClass1Reader reader;
    private String antenna;
    private ArrayList<Long> intervals = new ArrayList<>();
    private long interval = 0;
    private long startTime = 0;
    private long endTime = 0;
    private TagCounter tagCounter = new TagCounter();
    final private int wakeNum = 1;
    private ArrayList<Long> selectTime = new ArrayList<>();

    public ReaderOperation(AlienClass1Reader reader, String antenna) {
        this.reader = reader;
        this.antenna = antenna;
    }

    public TagCounter getTagCounter() {
        return tagCounter;
    }

    public void start(){
        try {
            reader.open();
            reader.setAntennaSequence(antenna);
        } catch (AlienReaderNotValidException e) {
            throw new RuntimeException(e);
        } catch (AlienReaderTimeoutException e) {
            throw new RuntimeException(e);
        } catch (AlienReaderConnectionException e) {
            throw new RuntimeException(e);
        } catch (AlienReaderException e) {
            throw new RuntimeException(e);
        }
    }

    public void end(){
        try {
            reader.close();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void intervalStart(Integer interval) {
        this.interval = interval;
        this.startTime = System.currentTimeMillis();
        this.tagCounter.refreshBeforeInterval();
    }

    public void intervalEnd() {
        this.endTime = System.currentTimeMillis();
        long elapsedTime = endTime - startTime;
        this.intervals.add(elapsedTime);
    }

    public void setFlag2A(int atten, String mask, int bank, int bitPointer, int bitLength)throws Exception{
        reader.setAcquireG2Count(0);
        reader.setAcqG2SL("All");
        reader.setRFAttenuation(atten);
        reader.setAcquireG2Session(2);
        reader.setAcqG2Mask(bank, bitPointer, bitLength, mask);
        reader.setAcquireTime(0);
        reader.setAcqG2MaskAction("AB");
        reader.g2Wake(wakeNum);
    }

    public void setFlag2B(int atten, String mask, int bank, int bitPointer, int bitLength)throws Exception{
        reader.setAcquireG2Count(0);
        reader.setAcqG2SL("All");
        reader.setRFAttenuation(atten);
        reader.setAcquireG2Session(2);
        reader.setAcqG2Mask(bank, bitPointer, bitLength, mask);
        reader.setAcquireTime(0);
        reader.setAcqG2MaskAction("BA");
        reader.g2Wake(wakeNum);
    }

    private void setUp(int atten, String target, String maskAction, int Q, int acquireTime) throws AlienReaderException {
        reader.setAcquireG2Count(1);
        reader.setRFAttenuation(atten);
        reader.setAcqG2Mask(1, 32, 0, "");
        reader.setAcquireG2Session(2);
        reader.setAcquireG2Selects(0);
        reader.setAcquireG2Cycles(1);
        reader.doReaderCommand("AcqG2QMax = " + Q);
        int q = Q;
        if (Q >= 11)
            q = 10;
        reader.doReaderCommand("AcqG2Q = " + q);
        reader.setAcquireTime(acquireTime);
        reader.setAcqG2MaskAction(maskAction);
        reader.setAcquireG2Target(target);
    }

    public void read(int atten, String target, String maskAction, int Q, int acquireTime)throws Exception{
        setUp(atten, target, maskAction, Q, acquireTime);
        reader.setAcqG2SL("All");
        long start = System.currentTimeMillis();
        Tag[] tags = reader.getCustomTagList();
        long end = System.currentTimeMillis();
        if (tags != null) {
            System.out.println(tags.length + "---------------" + "i" + "----------------");
            /*for (Tag tag : tags) {
                System.out.println(tag.getTagID());
                System.out.println(tag.getDiscoverTime());
            }*/
            this.tagCounter.readTags(tags);
        }
        else{
            System.out.println("----------------Null----------------");
        }
        System.out.println("Time:" + (end - start) + "\n");
    }

    public void readSL(int atten, String target, String maskAction, int Q, int acquireTime)throws Exception{
        setUp(atten, target, maskAction, Q, acquireTime);
        reader.setAcqG2SL("SL");
        long start = System.currentTimeMillis();
        Tag[] tags = reader.getCustomTagList();
        long end = System.currentTimeMillis();
        if (tags != null) {
            System.out.println(tags.length + "---------------" + "i" + "----------------");
            tagCounter.readTags(tags);
        }
        else{
            System.out.println("----------------Null----------------");
        }
        System.out.println("Time:" + (end - start) + "\n");
    }

    public void readSLForTargetNumAndTime(int atten, String target, String maskAction, int targetNum, int targetTime, ReadTimeEstimater estimater)throws Exception{
        ReadTimeEstimater.TimeTableElement element = estimater.estimate(targetNum);
        //setUp(atten, target, maskAction, element.Q, (int)element.firstFrameTime);
        setUp(atten, target, maskAction, 10, 2000);
        reader.setAcqG2SL("SL");
        long start = System.currentTimeMillis();
        long end = 0;
        while (targetNum > tagCounter.getTagReadAtInterval().size()) {
            Tag[] tags = reader.getCustomTagList();
            if (tags != null) {
                System.out.println(tags.length + "---------------" + "i" + "----------------");
                tagCounter.readTags(tags);
            }
            else{
                System.out.println("----------------Null----------------");
            }
            end = System.currentTimeMillis();
            System.out.println("Time:" + (end - start) + "\n");
            int remain = targetNum - tagCounter.getTagReadAtInterval().size();
            element = estimater.estimate(remain);
            reader.doReaderCommand("AcqG2QMax = " + element.Q);
            reader.doReaderCommand("AcqG2Q = " + element.Q);
            reader.setAcquireTime((int) element.firstFrameTime);
            if(end - start > targetTime){
                break;
            }
        }
        System.out.println("Tags read at interval " + tagCounter.getTagReadAtInterval().size() + "\n");
        System.out.println("Final Time:" + (end - start) + "\n");
    }

    public void readSLForTargetNumAndTimeAtInterval(int atten, String target, String maskAction, int targetNum, int targetTime, ReadTimeEstimater estimater)throws Exception{
        ReadTimeEstimater.TimeTableElement element = estimater.estimate(targetNum);
        //setUp(atten, target, maskAction, element.Q, (int)element.firstFrameTime);
        setUp(atten, target, maskAction, 10, 2000);
        reader.setAcqG2SL("SL");
        long start = System.currentTimeMillis();
        long end = 0;
        while (targetNum > tagCounter.getTagReadAtInterval().size()) {
            Tag[] tags = reader.getCustomTagList();
            if (tags != null) {
                System.out.println(tags.length + "---------------" + "i" + "----------------");
                tagCounter.intervalRead(tags, (int) this.interval);
            }
            else{
                System.out.println("----------------Null----------------");
            }
            end = System.currentTimeMillis();
            System.out.println("Time:" + (end - start) + "\n");
            int remain = targetNum - tagCounter.getTagReadAtInterval().size();
            element = estimater.estimate(remain);
            reader.doReaderCommand("AcqG2QMax = " + element.Q);
            reader.doReaderCommand("AcqG2Q = " + element.Q);
            reader.setAcquireTime((int) element.firstFrameTime);
            if(end - start > targetTime){
                break;
            }
        }
        System.out.println("Tags read at interval " + tagCounter.getTagReadAtInterval().size() + "\n");
        System.out.println("Final Time:" + (end - start) + "\n");
    }

    public void cutOffRead(int atten, String target, String maskAction, int Q, int acquireTime, int cutoffLevel) throws AlienReaderException {
        setUp(atten, target, maskAction, Q, acquireTime);
        long start = System.currentTimeMillis();
        Tag[] tags = reader.getCustomTagList();
        long end = System.currentTimeMillis();
        if (tags != null) {
            System.out.println(tags.length + "---------------" + "i" + "----------------");
            this.tagCounter.cutoffRead(tags, cutoffLevel);
        }
        else{
            System.out.println("----------------Null----------------");
        }
        System.out.println("Time:" + (end - start) + "\n");
    }

    public void negateSL(int atten) throws Exception {
        reader.setAcqG2SL("SL");
        reader.setAcquireG2Session(0);
        reader.setRFAttenuation(atten);
        reader.setAcqG2Mask(1, 32, 0, "");
        reader.setAcqG2MaskAction("B-");
        reader.g2Wake(wakeNum);
    }

    public void assertSL(int atten, String mask, int bank, int bitPointer, int bitLength) throws AlienReaderException {
        reader.setAcqG2SL("nSL");
        reader.setAcquireG2Session(0);
        reader.setRFAttenuation(atten);
        reader.setAcqG2MaskAction("A-");
        reader.setAcqG2Mask(bank, bitPointer, bitLength, mask);
        reader.g2Wake(wakeNum);
    }

    public void assertSLForBlock(int atten, List<MaskSelectAlgo.Result> block) throws AlienReaderException {
        reader.setAcqG2SL("nSL");
        reader.setAcquireG2Session(0);
        reader.setRFAttenuation(atten);
        reader.setAcqG2MaskAction("A-");
        long start = System.currentTimeMillis();
        for (MaskSelectAlgo.Result result : block) {
            for (MaskSelectAlgo.Mask mask : result.masks) {
                reader.setAcqG2Mask(1, mask.getStart() + 32, mask.getLength(), mask.getPattern());
                reader.g2Wake(wakeNum);
            }
        }
        long end = System.currentTimeMillis();
        System.out.println("Selection Time:" + (end - start) + "\n");
        this.selectTime.add(end - start);
    }

    public void saveToFile(String filePath, int N, int K, int m) {
        File file = new File(filePath);
        if(!file.exists()){
            file.mkdirs();
        }
        File infoFile = new File(filePath + "/info.txt");
        FileWriter infoWriter = null;
        try {
            infoWriter = new FileWriter(infoFile);
            infoWriter.write( "N: " + N + "\n");
            infoWriter.write( "K: " + K + "\n");
            infoWriter.write( "M: " + m + "\n");
            infoWriter.write("Reach K: " + this.tagCounter.reachK(K) + "\n");
            int i = 0;
            for(Long interval: this.intervals){
                infoWriter.write( "Interval: " + i + " Time: " + interval + "\n");
                i++;
            }
            infoWriter.flush();
            infoWriter.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        this.tagCounter.saveToFile(filePath, N, K, m);
    }

    public void saveBlocks(String filePath, List<List<MaskSelectAlgo.Result>> blocks) {
        File blockFile = new File(filePath + "/block.txt");
        FileWriter blockWriter = null;
        try {
            blockWriter = new FileWriter(blockFile);
            int i = 0;
            for (List<MaskSelectAlgo.Result> block : blocks) {
                blockWriter.write("Block: " + i + "\n");
                blockWriter.write("Time: " + selectTime.get(i) + "\n");
                int j = 0;
                for (MaskSelectAlgo.Result result : block) {
                    blockWriter.write("MaskSelectAlgo.Result: " + j + "\n");
                    int k = 0;
                    for (MaskSelectAlgo.Mask mask : result.masks) {
                        blockWriter.write("Mask: " + k + " bitStart: " + mask.start + " bitLength: " + mask.length + " pattern: " + mask.pattern + "\n");
                        k++;
                    }
                    String covered = "";
                    for (Integer coveredTag : result.covered) {
                        covered = covered  + coveredTag + " ";
                    }
                    blockWriter.write("Covered: " + covered + "\n");
                    j++;
                }
                i++;
                blockWriter.write("\n");
            }
            blockWriter.flush();
            blockWriter.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

    }

    public static void main(String[] args) throws Exception {
        AlienClass1Reader reader = new AlienClass1Reader();
        try {
            reader = AlienUtil.initReader(AlienUtil.IP);
        } catch (AlienReaderException e) {
            throw new RuntimeException(e);
        }
        ReaderOperation operation = new ReaderOperation(reader, "3");
        operation.start();
        operation.negateSL(0);
        for (int i = 0; i < 50; i++) {
            File file = new File("./SelectTime/3F"+ i +".txt");
            FileWriter fw = new FileWriter(file);
            for (int bytes = 1; bytes <= 12; bytes++) {

                // 构造 mask 字符串，例如："FF FF FF"
                StringBuilder sb = new StringBuilder();
                for (int j = 0; j < bytes; j++) {
                    if (j > 0) sb.append(" ");
                    sb.append("3F");
                }
                String mask = sb.toString();

                int bitLength = bytes * 8;

                long start = System.currentTimeMillis();

                // 重复调用 10 次
                for (int j = 0; j < 10; j++) {
                    operation.assertSL(0, mask, 1, 32, bitLength);
                }

                long end = System.currentTimeMillis();
                System.out.println("Bytes: " + bytes +
                        ", BitLength: " + bitLength +
                        ", Time: " + (end - start) + " ms\n");
                fw.write("Bytes: " + bytes +
                        " , BitLength: " + bitLength +
                        " , Time: " + (end - start) + " ms\n");
            }
            fw.flush();
            fw.close();
        }

        operation.readSL(0,"A", "A-", 10, 1000);
        operation.readSL(0,"B", "A-", 10, 1000);
        operation.readSL(0,"A", "A-", 10, 1000);
        operation.readSL(0,"B", "A-", 10, 1000);
        operation.end();
    }
}
