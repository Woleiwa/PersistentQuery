package Strategy;

import com.alien.enterpriseRFID.reader.*;
import com.alien.enterpriseRFID.tags.Tag;

import java.io.File;
import java.io.FileWriter;
import java.io.Reader;
import java.util.ArrayList;

public class ReaderOperation {
    private AlienClass1Reader reader;
    private String antenna;
    private Integer intervalNum;
    private long startTime = 0;
    private ArrayList<Long> intervals = new ArrayList<>();
    private ArrayList<Double>readPercentages = new ArrayList<>();
    private long Interval = 0;
    private Integer intervalCount = 0;
    private TagCounter tagCounter = new TagCounter();

    public ReaderOperation(AlienClass1Reader reader, String antenna, Integer intervalNum) {
        this.reader = reader;
        this.antenna = antenna;
        this.intervalNum = intervalNum;
    }

    public TagCounter getTagCounter() {
        return tagCounter;
    }

    public void start(){
        startTime = System.currentTimeMillis();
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

    public void setFlag2A(int atten, String mask, int bank, int bitPointer, int bitLength)throws Exception{
        reader.setAcquireG2Count(0);
        reader.setAcqG2SL("All");
        reader.setRFAttenuation(atten);
        reader.setAcquireG2Session(2);
        reader.setAcqG2Mask(bank, bitPointer, bitLength, mask);
        reader.setAcquireTime(0);
        reader.setAcqG2MaskAction("AB");
        reader.g2Wake(1);
    }

    public void setFlag2B(int atten, String mask, int bank, int bitPointer, int bitLength)throws Exception{
        reader.setAcquireG2Count(0);
        reader.setAcqG2SL("All");
        reader.setRFAttenuation(atten);
        reader.setAcquireG2Session(2);
        reader.setAcqG2Mask(bank, bitPointer, bitLength, mask);
        reader.setAcquireTime(0);
        reader.setAcqG2MaskAction("BA");
        reader.g2Wake(1);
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
            for (Tag tag : tags) {
                System.out.println(tag.getTagID());
            }
        }
        else{
            System.out.println("----------------Null----------------");
        }
        System.out.println("Time:" + (end - start) + "\n");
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
        reader.g2Wake(4);
    }

    public void assertSL(int atten, String mask, int bank, int bitPointer, int bitLength) throws AlienReaderException {
        reader.setAcqG2SL("nSL");
        reader.setAcquireG2Session(0);
        reader.setRFAttenuation(atten);
        reader.setAcqG2Mask(bank, bitPointer, bitLength, mask);
        reader.setAcqG2MaskAction("A-");
        reader.g2Wake(1);
    }

    public static void main(String[] args) throws Exception {
        AlienClass1Reader reader = new AlienClass1Reader();
        try {
            reader = AlienUtil.initReader(AlienUtil.IP);
        } catch (AlienReaderException e) {
            throw new RuntimeException(e);
        }
        ReaderOperation operation = new ReaderOperation(reader, "3", 100);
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
