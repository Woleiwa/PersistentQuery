import Strategy.*;
import com.alien.enterpriseRFID.reader.AlienClass1Reader;
import com.alien.enterpriseRFID.reader.AlienReaderException;

import java.util.ArrayList;
import java.util.List;

public class ReadAllTags {

    private static void testDifferentNums(ArrayList<String> epcs, ReaderOperation operation, TagCounter tagCounter) throws Exception {
        ArrayList<String> bins = new ArrayList<>();
        for (String hex : epcs) {
            bins.add(MaskSelectAlgo.hexToBin96(hex));
        }

        int m = 100;
        int maxLen = 16;

        List<MaskSelectAlgo.Result> results = new ArrayList<>();
        for (int i = 5; i <= 200; i+=5){
            results.add(MaskSelectAlgo.greedySelectMasks(bins, i, maxLen));
        }
        ReadTimeEstimater readTimeEstimater = new ReadTimeEstimater(1000);
        for (MaskSelectAlgo.Result rst : results) {

            System.out.println("覆盖标签: " + rst.covered);
            System.out.println("覆盖数目: " + rst.covered.size());
            System.out.println("掩码个数: " + rst.masks.size());
            operation.negateSL(0);
            operation.setFlag2A(0, "", 1, 32, 0);
            for (MaskSelectAlgo.Mask mask : rst.masks) {
                System.out.println(MaskSelectAlgo.formatMask(mask));
                operation.assertSL(0, mask.getPattern(),1, mask.getStart() + 32, mask.getLength());
            }

            ReadTimeEstimater.TimeTableElement element = readTimeEstimater.estimate(m);
            System.out.println("Estimate time :" + element.totalTime);
            for(int i = 0; i < 50; i++) {
                tagCounter.refreshBeforeInterval();
                long start = System.currentTimeMillis();
                operation.setFlag2B(0, "", 1, 32, 0);
                operation.readSLForTargetNumAndTime(0, "B", "B-", rst.covered.size(), 2000, readTimeEstimater);
                long end = System.currentTimeMillis();
                System.out.println("Pass time : " + (end - start));
            }
        }

    }


    private static void testBIBD(ArrayList<String> epcs, ReaderOperation operation, TagCounter tagCounter) throws Exception {
        ArrayList<String> bins = new ArrayList<>();
        for (String hex : epcs) {
            bins.add(MaskSelectAlgo.hexToBin96(hex));
        }


        List<List<MaskSelectAlgo.Result>> results = new ArrayList<>();
        ReadTimeEstimater readTimeEstimater = new ReadTimeEstimater(1000);
        int N = 100;
        int K = 30;
        int m = 30;

        results = MaskSelectAlgo.generateBIBDBlocks(bins, N, K, m, 20);
        ParameterHandle handle = new ParameterHandle(N, K, m);
        System.out.println(handle.getl());
        System.out.println(handle.getj());
        System.out.println(results.size());
        int interval = 0;
        for (List<MaskSelectAlgo.Result> rst : results) {
            operation.negateSL(0);
            operation.setFlag2A(0, "", 1, 32, 0);
            for (MaskSelectAlgo.Result pack : rst) {
                System.out.println(pack.covered.size());
                for (MaskSelectAlgo.Mask mask : pack.masks) {
                    System.out.println(MaskSelectAlgo.formatMask(mask));
                    operation.assertSL(0, mask.getPattern(),1, mask.getStart() + 32, mask.getLength());
                }
            }
            ReadTimeEstimater.TimeTableElement element = readTimeEstimater.estimate(m);
            System.out.println("Estimate time :" + element.totalTime);

            for(int i = 0; i < handle.getReadTime(); i++) {
                operation.intervalStart(interval);
                tagCounter.refreshBeforeInterval();
                long start = System.currentTimeMillis();
                operation.setFlag2B(0, "", 1, 32, 0);
                operation.readSLForTargetNumAndTimeAtInterval(0, "B", "B-", m, 2000, readTimeEstimater);
                long end = System.currentTimeMillis();
                System.out.println("Pass time : " + (end - start));
                operation.intervalEnd();
                interval++;
            }

        }
        operation.saveToFile("test", N, K, m);
        operation.saveBlocks("test", results);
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
        operation.setFlag2A(0, "", 1, 32, 0);
        operation.read(0, "A", "-A", 10, 1500);
        operation.read(0, "A", "-A", 10, 1500);
        operation.read(0, "A", "-A", 10, 1500);
        operation.read(0, "A", "-A", 10, 1000);
        operation.read(0, "A", "-A", 10, 1000);
        operation.read(0, "A", "-A", 10, 1000);
        operation.read(0, "A", "-A", 10, 1000);


        TagCounter tagCounter = operation.getTagCounter();
        ArrayList<String> epcs = tagCounter.getEpcs();
        System.out.println(epcs.size());
        //tagCounter.printTags();
        //testDifferentNums(epcs, operation, tagCounter);
        testBIBD(epcs, operation, tagCounter);
        operation.end();
    }
}
