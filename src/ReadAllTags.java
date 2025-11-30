import Strategy.AlienUtil;
import Strategy.MaskSelectAlgo;
import Strategy.ReaderOperation;
import Strategy.TagCounter;
import com.alien.enterpriseRFID.reader.AlienClass1Reader;
import com.alien.enterpriseRFID.reader.AlienReaderException;

import java.util.ArrayList;
import java.util.List;

public class ReadAllTags {
    public static void main(String[] args) throws Exception {
        AlienClass1Reader reader = new AlienClass1Reader();
        try {
            reader = AlienUtil.initReader(AlienUtil.IP);
        } catch (AlienReaderException e) {
            throw new RuntimeException(e);
        }
        ReaderOperation operation = new ReaderOperation(reader, "3", 100);
        operation.start();
        operation.setFlag2A(0, "", 1, 32, 0);
        operation.read(0, "A", "-A", 10, 1000);
        operation.read(0, "A", "-A", 10, 1000);
        operation.read(0, "A", "-A", 10, 1000);
        operation.read(0, "A", "-A", 10, 1000);
        operation.read(0, "A", "-A", 10, 1000);
        operation.read(0, "A", "-A", 10, 1000);
        operation.read(0, "A", "-A", 10, 1000);


        TagCounter tagCounter = operation.getTagCounter();
        ArrayList<String> epcs = tagCounter.getEpcs();
        System.out.println(epcs.size());
        //tagCounter.printTags();


        ArrayList<String> bins = new ArrayList<>();
        for (String hex : epcs) {
            bins.add(MaskSelectAlgo.hexToBin96(hex));
        }

        int m = 20;
        int maxLen = 16;

        List<MaskSelectAlgo.Result> results = MaskSelectAlgo.generateDisjointBlocks(bins, 10, 20, 16);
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
            operation.readSL(0, "A", "-A", 10, 1000);
            operation.readSL(0, "A", "-A", 10, 1000);
        }

        operation.end();
    }
}
