package Strategy;

public class ReadTimeEstimater {
    static final private double Tau_s = 4.2;   // 成功槽时间
    static final private double Tau_e = 1.0;   // 空槽时间
    static final private double Tau_c = 1.2;   // 碰撞槽时间
    static final private double Tau_M = 50;    // frame 固定开销（例如前导/应答/协议开销）

    public static class TimeTableElement {
        public int Q;
        public double totalTime;
        public double firstFrameTime;

        public TimeTableElement(int q, double totalTime, double firstFrameTime) {
            this.Q = q;
            this.totalTime = totalTime;
            this.firstFrameTime = firstFrameTime;
        }
    }

    private TimeTableElement[] table;
    private double[] dp; // dp[n] minimal expected time to finish reading n tags
    private int maxN;
    private final int MAX_Q_SEARCH = 16; // 上限 Q 搜索范围（可调整）

    public ReadTimeEstimater(int maxTags) {
        this.maxN = maxTags;
        this.table = new TimeTableElement[maxTags + 1];
        this.dp = new double[maxTags + 1];
        for (int i = 0; i <= maxTags; ++i) dp[i] = Double.POSITIVE_INFINITY;
        dp[0] = 0.0;
        table[0] = new TimeTableElement(0, 0.0, 0.0);
        buildTable();
    }

    // 计算某个槽的精确组合概率
    private double pIdle(int N, long S) {
        if (S <= 0) return 0.0;
        // (1 - 1/S)^N
        return Math.pow(1.0 - 1.0 / S, N);
    }

    private double pSuccess(int N, long S) {
        if (S <= 0) return 0.0;
        // N * (1/S) * (1 - 1/S)^(N-1)
        if (N == 0) return 0.0;
        return N * (1.0 / S) * Math.pow(1.0 - 1.0 / S, N - 1);
    }

    private double pCollision(int N, long S) {
        double idle = pIdle(N, S);
        double succ = pSuccess(N, S);
        double c = 1.0 - idle - succ;
        if (c < 0) return 0.0;
        return c;
    }

    // 计算 first frame 时间（使用精确组合概率）
    private double firstFrameTime(int N, int Q) {
        long S = 1L << Q;
        double idle = pIdle(N, S);
        double succ = pSuccess(N, S);
        double coll = 1.0 - idle - succ;
        // 每个 slot 的平均时间，再乘以槽数，加上固定开销
        double perSlotAvg = idle * Tau_e + succ * Tau_s + coll * Tau_c;
        double frameTime = S * perSlotAvg  + Tau_M;
        return frameTime;
    }

    // 期望的成功标签数（严格的期望）
    private double expectedSuccess(double n, int Q) {
        long S = 1L << Q;
        if (n <= 0) return 0.0;
        // E[success] = n * (1 - 1/S)^(n-1)
        return n * Math.pow(1.0 - 1.0 / S, (int)Math.max(0, Math.round(n) - 1));
    }

    // 构建 DP 表格（从 1 到 maxN）
    private void buildTable() {
        for (int n = 1; n <= maxN; ++n) {
            double bestTime = Double.POSITIVE_INFINITY;
            int bestQ = 0;
            double bestFirst = 0.0;

            // 尝试 Q 从 0 到 MAX_Q_SEARCH
            for (int q = 0; q <= MAX_Q_SEARCH; ++q) {
                if (q >= 62) break; // 保护位移
                long S = 1L << q;
                // 如果槽数远大于标签数也允许，但计算量增加
                double first = firstFrameTime(n, q);
                // 严格期望成功数（使用 n 的整数近似）
                double expSucc = n * Math.pow(1.0 - 1.0 / (double) S, Math.max(0, n - 1));
                // 若期望成功数非常小（< 0.5），跳过避免无限循环
                if (expSucc < 0.5) continue;
                int succRound = (int) Math.max(1, Math.round(expSucc)); // 至少减少 1
                int nextN = Math.max(0, n - succRound);

                double candidate = first + dp[nextN];
                if (candidate < bestTime) {
                    bestTime = candidate;
                    bestQ = q;
                    bestFirst = first;
                }
            }

            // 如果所有 q 都被跳过（可能因为 expSucc 太小），我们选择一个 fallback:
            if (Double.isInfinite(bestTime)) {
                // 增加 Q 到更大范围尝试一次（避免极端情况）
                for (int q = MAX_Q_SEARCH + 1; q <= MAX_Q_SEARCH + 8; ++q) {
                    long S = 1L << q;
                    double first = firstFrameTime(n, q);
                    double expSucc = n * Math.pow(1.0 - 1.0 / (double) S, Math.max(0, n - 1));
                    if (expSucc < 1e-6) continue;
                    int succRound = (int) Math.max(1, Math.round(expSucc));
                    int nextN = Math.max(0, n - succRound);
                    double candidate = first + dp[nextN];
                    if (candidate < bestTime) {
                        bestTime = candidate;
                        bestQ = q;
                        bestFirst = first;
                    }
                }
            }

            // 若仍然没有可行解（极端），设为极大值
            if (Double.isInfinite(bestTime)) {
                bestTime = 1e12; // 一个很大的数作为占位
            }

            dp[n] = bestTime;
            table[n] = new TimeTableElement(bestQ, bestTime, bestFirst);
        }
    }

    // 外部查询：给定标签数 n，返回估计元素
    public TimeTableElement estimate(int n) {
        if (n < 0) n = 0;
        if (n > maxN) {
            // 若超出构建范围，临时扩展（简单粗暴）
            ReadTimeEstimater bigger = new ReadTimeEstimater(n);
            return bigger.estimate(n);
        }
        return table[n];
    }

    // 打印部分结果用于调试
    public void printTable(int upto) {
        int lim = Math.min(upto, maxN);
        System.out.println(String.format("n\tQ\tfirstFrame(s)\ttotalTime(s)"));
        for (int i = 1; i <= lim; ++i) {
            TimeTableElement e = table[i];
            System.out.println(String.format("%d\t%d\t%.3f\t%.3f", i, e.Q, e.firstFrameTime, e.totalTime));
        }
    }

    // 简单 main 用法示例
    public static void main(String[] args) {
        int MAX = 1000; // 构建到 200 个标签（可调整）
        ReadTimeEstimater r = new ReadTimeEstimater(MAX);

        // 打印 1..30 个标签的估计
        r.printTable(60);

        // 查询单个例子
        int n = 100;
        TimeTableElement e = r.estimate(n);
        System.out.println(String.format("Estimate for N=%d : Q=%d, firstFrame=%.3f s, total=%.3f s",
                n, e.Q, e.firstFrameTime, e.totalTime));
    }
}
