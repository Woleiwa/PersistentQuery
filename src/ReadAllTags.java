import Strategy.AlienUtil;
import Strategy.MaskSelectAlgo;
import Strategy.ReaderOperation;
import Strategy.TagCounter;
import com.alien.enterpriseRFID.reader.AlienClass1Reader;
import com.alien.enterpriseRFID.reader.AlienReaderException;

import java.util.ArrayList;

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
        operation.setFlag2A(0, "E2 80", 1, 32, 16);
        operation.read(0, "A", "-A", 6, 500);
        operation.read(0, "A", "-A", 6, 500);
        operation.read(0, "A", "-A", 6, 500);

        TagCounter tagCounter = operation.getTagCounter();
        tagCounter.printTags();
        ArrayList<String> epcs = tagCounter.getEpcs();

        ArrayList<String> bins = new ArrayList<>();
        for (String hex : epcs) {
            bins.add(MaskSelectAlgo.hexToBin96(hex));
        }

        int m = 20;
        int maxLen = 16;

        MaskSelectAlgo.Result rst = MaskSelectAlgo.greedySelectMasks(bins, m, maxLen);

        System.out.println("目标覆盖 = " + m);
        System.out.println("实际覆盖 = " + rst.covered.size());
        System.out.println("掩码数量 = " + rst.masks.size());

        for (MaskSelectAlgo.Mask mask : rst.masks) {
            System.out.println(MaskSelectAlgo.formatMask(mask));
        }

        operation.end();
    }
}
