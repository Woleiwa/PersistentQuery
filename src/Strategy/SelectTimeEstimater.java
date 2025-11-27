package Strategy;

public class SelectTimeEstimater {
    private static final double ONE_BIT_COST = 0.048355493069761786;
    private static final double ZERO_BIT_COST = 0.02749491020679825;
    private static final double BASE_COST = 31.0792993000556;

    private static String toFixedBinary(int value, int width) {
        String bin = Integer.toBinaryString(value);
        while (bin.length() < width) {
            bin = "0" + bin;
        }
        return bin.substring(bin.length() - width);
    }

    private static String hexToBin(String hex) {
        StringBuilder sb = new StringBuilder();
        for (char c : hex.toCharArray()) {
            sb.append(String.format("%4s", Integer.toBinaryString(Integer.parseInt(String.valueOf(c), 16)))
                    .replace(' ', '0'));
        }
        return sb.toString();
    }


    public static double estimate(int bitPointer, int bitLength, String mask){
        mask = mask.replaceAll(" ", "");
        int a = 0;
        int b = 0;

        String bin = hexToBin(mask);
        System.out.println(mask);
        System.out.println(bin);
        for (int i = 0; i < bitLength; i++) {
            if (bin.charAt(i) == '1') a++;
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

        return predMs;
    }
}
