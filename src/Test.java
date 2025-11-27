import Strategy.AlienUtil;
import Strategy.ReaderOperation;
import com.alien.enterpriseRFID.reader.AlienClass1Reader;
import com.alien.enterpriseRFID.reader.AlienReaderException;
import com.alien.enterpriseRFID.tags.Tag;

import java.util.HashSet;

public class Test {
    public static void main(String[] args) {
        AlienClass1Reader reader = new AlienClass1Reader();
        try {
            reader = AlienUtil.initReader(AlienUtil.IP);
        } catch (AlienReaderException e) {
            throw new RuntimeException(e);
        }
        ReaderOperation operation = new ReaderOperation(reader, "3", 100);
        operation.start();
        try {
            operation.negateSL(0);
            operation.assertSL(0, "D3 50", 1, 60 + 32, 14);
            //operation.assertSL(0, "A6 AD", 1, 61 + 32, 16);
            operation.readSL(0,"A", "A-", 10, 1000);
            operation.readSL(0,"A", "A-", 10, 1000);
            operation.readSL(0,"B", "A-", 10, 1000);
            operation.readSL(0,"B", "A-", 10, 1000);

            operation.negateSL(0);
            operation.assertSL(0, "AF", 1, 124, 4);
            operation.assertSL(0, "2F", 1, 124, 4);
            operation.readSL(0,"A", "A-", 10, 1000);
            operation.readSL(0,"B", "A-", 10, 1000);

            operation.negateSL(0);
            operation.assertSL(0, "BF", 1, 124, 4);
            operation.readSL(0,"A", "A-", 10, 1000);
            operation.readSL(0,"B", "A-", 10, 1000);


            operation.negateSL(0);
            operation.assertSL(0, "EF", 1, 124, 4);
            operation.readSL(0,"A", "A-", 10, 1000);
            operation.readSL(0,"B", "A-", 10, 1000);

            operation.negateSL(0);
            operation.assertSL(0, "7F", 1, 124, 4);
            operation.readSL(0,"A", "A-", 10, 1000);
            operation.readSL(0,"B", "A-", 10, 1000);

        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        operation.end();
    }
}
