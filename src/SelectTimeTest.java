import Strategy.AlienUtil;
import Strategy.ReaderOperation;
import com.alien.enterpriseRFID.reader.AlienClass1Reader;
import com.alien.enterpriseRFID.reader.AlienReaderException;
import Strategy.SelectTimeEstimater;

import java.io.FileWriter;
import java.io.IOException;
import java.util.Random;

public class SelectTimeTest {

    private static final double ONE_BIT_COST = 0.048355493069761786;
    private static final double ZERO_BIT_COST = 0.02749491020679825;
    private static final double BASE_COST = 31.0792993000556;

    public static void main(String[] args) {

        AlienClass1Reader reader;
        try {
            reader = AlienUtil.initReader(AlienUtil.IP);
        } catch (AlienReaderException e) {
            throw new RuntimeException(e);
        }

        ReaderOperation operation = new ReaderOperation(reader, "3", 100);
        operation.start();

        Random rand = new Random();

        try (FileWriter fw = new FileWriter("SelectTimingResult2.csv", false)) {

            fw.write("bitLength,bitPointer,maskHex,maskBits,a,b,predMs,actualMs,diffMs,relative\n");
            System.out.println("bitLength,bitPointer,maskHex,maskBits,a,b,predMs,actualMs,diffMs,relative");

            for (int i = 0; i < 100; i++) {

                int bitLength = rand.nextInt(97);

                int hexLen = (int) Math.ceil(bitLength / 8.0);
                StringBuilder hexMask = new StringBuilder();
                for (int h = 0; h < hexLen; h++) {
                    int val = rand.nextInt(256);
                    hexMask.append(String.format("%02X", val));
                }
                String maskHex = hexMask.toString();

                StringBuilder bin = new StringBuilder();
                for (int idx = 0; idx < maskHex.length(); idx += 2) {
                    String byteStr = maskHex.substring(idx, Math.min(idx + 2, maskHex.length()));
                    int byteVal = Integer.parseInt(byteStr, 16);
                    bin.append(String.format("%8s", Integer.toBinaryString(byteVal)).replace(' ', '0'));
                }

                String maskBits = bin.substring(0, Math.min(bitLength, bin.length()));

                int bitPointer = 32;
                if (bitLength < 96) {
                    bitPointer = rand.nextInt(96 - bitLength) + 32;
                }

                int a = 0, b = 0;
                for (char c : maskBits.toCharArray()) {
                    if (c == '1') a++;
                    else b++;
                }

                String bitLengthField = toFixedBinary(bitLength, 8);
                for (char c : bitLengthField.toCharArray()) {
                    if (c == '1') a++;
                    else b++;
                }

                String bitPointerField = toFixedBinary(bitPointer, 8);
                for (char c : bitPointerField.toCharArray()) {
                    if (c == '1') a++;
                    else b++;
                }

                double predMs = a * ONE_BIT_COST + b * ZERO_BIT_COST + BASE_COST;
                double estimate = SelectTimeEstimater.estimate(bitPointer, bitLength, maskHex);
                System.out.println(estimate - predMs);

                double actualMs;
                long start = System.nanoTime();
                String formattedHex = formatHexWithSpaces(maskHex);

                try {
                    for (int j = 0; j < 20; j++) {
                        operation.assertSL(0, formattedHex, 1, bitPointer, bitLength);
                    }
                } catch (AlienReaderException e) {
                    System.err.println("Reader error, skipping");
                    continue;
                }
                long end = System.nanoTime();

                actualMs = (end - start) / 2e7;

                double diff = actualMs - predMs;
                double relative = diff / predMs;

                String line = String.format(
                        "%d,%d,%s,%s,%d,%d,%.4f,%.4f,%.4f,%.6f%n",
                        bitLength,
                        bitPointer,
                        formattedHex,
                        maskBits,
                        a,
                        b,
                        predMs,
                        actualMs,
                        diff,
                        relative
                );

                fw.write(line);
                fw.flush();

                System.out.print(line);
            }

            System.out.println("=== Test Completed ===");
            System.out.println("Results saved to: SelectTimingResult1.csv");

        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        operation.end();
    }

    private static String toFixedBinary(int value, int width) {
        String bin = Integer.toBinaryString(value);
        while (bin.length() < width) {
            bin = "0" + bin;
        }
        return bin.substring(bin.length() - width);
    }

    private static String formatHexWithSpaces(String hex) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < hex.length(); i += 2) {
            if (i > 0) sb.append(" ");
            sb.append(hex.substring(i, i + 2));
        }
        return sb.toString();
    }
}
