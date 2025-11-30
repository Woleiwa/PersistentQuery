package Strategy;

import java.util.*;

public class MaskSelectAlgo {

    /** 掩码对象 */
    public static class Mask {
        int start;
        int length;
        String pattern;

        public Mask(int start, int length, String pattern) {
            this.start = start;
            this.length = length;
            this.pattern = pattern;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            Mask mask = (Mask) o;
            return start == mask.start &&
                    length == mask.length &&
                    Objects.equals(pattern, mask.pattern);
        }

        @Override
        public int hashCode() {
            return Objects.hash(start, length, pattern);
        }

        @Override
        public String toString() {
            return "Mask(" + start + ", " + length + ", " + pattern + ")";
        }

        public int getStart() {
            return start;
        }

        public int getLength() {
            return length;
        }

        public String getPattern() {
            return bitToHexSpaced(padTo8Bits(pattern));
        }
    }
    /** -----------------------------
     *  EPC hex → 96-bit binary
     * ------------------------------ */
    public static String hexToBin96(String hex) {
        hex = hex.trim().replace(" ", "").toUpperCase();
        if (hex.length() != 24)
            throw new IllegalArgumentException("EPC 必须是 24 hex（=96 bit）");

        long high = Long.parseUnsignedLong(hex.substring(0, 16), 16);
        long low  = Long.parseUnsignedLong(hex.substring(16), 16);

        String highBin = String.format("%064d", new java.math.BigInteger(Long.toBinaryString(high)));
        String lowBin  = String.format("%032d", new java.math.BigInteger(Long.toBinaryString(low)));

        return highBin + lowBin;  // 总 96 bit
    }

    /** -----------------------------
     *  构建 mask → 覆盖标签集合
     * ------------------------------ */
    public static Map<Mask, Set<Integer>> buildMaskIndex(List<String> bins, int maxMaskLen) {
        Map<Mask, Set<Integer>> maskToTags = new HashMap<>();
        int n = bins.size();

        for (int idx = 0; idx < n; idx++) {
            String b = bins.get(idx);

            for (int start = 0; start < 96; start++) {
                for (int L = 1; L <= maxMaskLen; L++) {
                    if (start + L > 96) break;

                    String pat = b.substring(start, start + L);
                    Mask mask = new Mask(start, L, pat);

                    maskToTags.computeIfAbsent(mask, k -> new HashSet<>()).add(idx);
                }
            }
            //System.out.println(maskToTags.get(new Mask(0, 1, "1")));
        }
        return maskToTags;
    }

    /** -----------------------------
     *  贪心选掩码覆盖 m 个标签
     * ------------------------------ */
    public static Result greedySelectMasks(List<String> bins, int m, int maxMaskLen) {

        Map<Mask, Set<Integer>> maskToTags = buildMaskIndex(bins, maxMaskLen);

        List<Mask> selectedMasks = new ArrayList<>();
        Set<Integer> covered = new HashSet<>();

        while (covered.size() < m) {
            Mask bestMask = null;
            int bestGain = 0;
            int need = m - covered.size();

            // 找到最佳 mask
            for (Map.Entry<Mask, Set<Integer>> entry : maskToTags.entrySet()) {
                Mask mask = entry.getKey();
                Set<Integer> tags = entry.getValue();

                int gain = 0;
                for (Integer t : tags) {
                    if (!covered.contains(t)) gain++;
                }

                if (gain > 0 && gain <= need && gain > bestGain) {
                    bestGain = gain;
                    bestMask = mask;
                }
            }

            if (bestMask == null) {
                // 允许超过一点
                for (Map.Entry<Mask, Set<Integer>> entry : maskToTags.entrySet()) {
                    Mask mask = entry.getKey();
                    Set<Integer> tags = entry.getValue();
                    int gain = 0;
                    for (Integer t : tags) {
                        if (!covered.contains(t)) gain++;
                    }
                    if (gain > bestGain) {
                        bestGain = gain;
                        bestMask = mask;
                    }
                }
            }

            if (bestMask == null) break;

            selectedMasks.add(bestMask);
            covered.addAll(maskToTags.get(bestMask));
        }

        return new Result(selectedMasks, covered);
    }

    /** -----------------------------
     *  贪心选掩码覆盖 m 个标签（禁止 mask 覆盖 forbidden 标签）
     * ------------------------------ */
    public static Result greedySelectMasksWithForbidden(
            List<String> bins, int m, int maxMaskLen, Set<Integer> forbidden) {

        Map<Mask, Set<Integer>> maskToTags = buildMaskIndex(bins, maxMaskLen);

        List<Mask> selectedMasks = new ArrayList<>();
        Set<Integer> covered = new HashSet<>();

        while (covered.size() < m) {
            Mask bestMask = null;
            int bestGain = 0;
            int need = m - covered.size();

            for (Map.Entry<Mask, Set<Integer>> entry : maskToTags.entrySet()) {
                Mask mask = entry.getKey();
                Set<Integer> tags = entry.getValue();

                // ---------- ★ 核心修复：mask 不得覆盖 forbidden ----------
                boolean touchesForbidden = false;
                for (Integer t : tags) {
                    if (forbidden.contains(t)) {
                        touchesForbidden = true;
                        break;
                    }
                }
                if (touchesForbidden) continue;
                // ---------------------------------------------------------

                int gain = 0;
                for (Integer t : tags) {
                    if (!covered.contains(t)) {
                        gain++;
                    }
                }

                if (gain > 0 && gain <= need && gain > bestGain) {
                    bestGain = gain;
                    bestMask = mask;
                }
            }

            // 第二轮放宽 gain<=need 的条件
            if (bestMask == null) {
                for (Map.Entry<Mask, Set<Integer>> entry : maskToTags.entrySet()) {
                    Mask mask = entry.getKey();
                    Set<Integer> tags = entry.getValue();

                    // ★ 仍然不能覆盖 forbidden
                    boolean touchesForbidden = false;
                    for (Integer t : tags) {
                        if (forbidden.contains(t)) {
                            touchesForbidden = true;
                            break;
                        }
                    }
                    if (touchesForbidden) continue;

                    int gain = 0;
                    for (Integer t : tags) {
                        if (!covered.contains(t)) {
                            gain++;
                        }
                    }

                    if (gain > bestGain) {
                        bestGain = gain;
                        bestMask = mask;
                    }
                }
            }

            if (bestMask == null) break;

            selectedMasks.add(bestMask);

            for (Integer t : maskToTags.get(bestMask)) {
                if (!forbidden.contains(t)) {
                    covered.add(t);
                }
            }
        }

        return new Result(selectedMasks, covered);
    }


    public static List<Result> generateDisjointBlocks(
            List<String> bins, int l, int m, int maxMaskLen) {

        List<Result> blocks = new ArrayList<>();

        // 被分配出去的标签
        Set<Integer> forbidden = new HashSet<>();

        for (int i = 0; i < l; i++) {

            Result rst = greedySelectMasksWithForbidden(bins, m, maxMaskLen, forbidden);

            if (rst.covered.size() < m) {
                System.out.println("无法构造第 " + (i+1) + " 个 block：不足 m 个标签可选");
                break;
            }

            // 加入结果
            blocks.add(rst);

            // 不允许下一个 block 再选这些标签
            forbidden.addAll(rst.covered);
        }

        return blocks;
    }


    /** 结果封装 */
    public static class Result {
        public List<Mask> masks;
        public Set<Integer> covered;

        public Result(List<Mask> masks, Set<Integer> covered) {
            this.masks = masks;
            this.covered = covered;
        }
    }


    /* ----------------------------------------------------
     *  下面是你要的：mask.bit → padded → hex → space
     * ---------------------------------------------------- */

    public static String padTo8Bits(String bitStr) {
        int L = bitStr.length();
        int paddedLen = ((L + 7) / 8) * 8;  // 向上取整到 8 的倍数
        return String.format("%-" + paddedLen + "s", bitStr).replace(' ', '0');
    }

    public static String bitToHexSpaced(String paddedBits) {
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < paddedBits.length(); i += 8) {
            String byteBits = paddedBits.substring(i, i + 8);
            int val = Integer.parseInt(byteBits, 2);
            sb.append(String.format("%02X", val));
            if (i + 8 < paddedBits.length()) sb.append(" ");
        }
        return sb.toString();
    }

    /** 将 mask 转成你要的格式 */
    public static String formatMask(Mask mask) {
        String padded = padTo8Bits(mask.pattern);
        String hex = bitToHexSpaced(padded);

        return String.format(
                "start=%d len=%d bit=%s  padded=%s  hex=%s",
                mask.start, mask.length, mask.pattern, padded, hex
        );
    }


    // ------------------- 测试 ---------------------
    public static void main(String[] args) {

        ArrayList<String> hexEPCs = new ArrayList<>();
        hexEPCs.add("300833B2DDD9014000000001");
        hexEPCs.add("300833B2DDD9014000000002");
        hexEPCs.add("300833B2DDD9014000000003");

        // 转成 96-bit binary
        ArrayList<String> bins = new ArrayList<>();
        for (String hex : hexEPCs) {
            bins.add(hexToBin96(hex));
        }

        int m = 2;
        int maxLen = 16;

        Result rst = greedySelectMasks(bins, m, maxLen);

        System.out.println("目标覆盖 = " + m);
        System.out.println("实际覆盖 = " + rst.covered.size());
        System.out.println("掩码数量 = " + rst.masks.size());

        for (Mask mask : rst.masks) {
            System.out.println(formatMask(mask));
        }
    }
}
