package Strategy;

public class  ParameterHandle {
    private int N;
    private int K;
    private int m;

    private int bestN;
    private int bestM;
    private int l;
    private int j;
    private int q;
    private int p;
    private int score;   // (N'*m')/K，整数

    public ParameterHandle(int N, int K, int m) {
        this.N = N;
        this.K = K;
        this.m = m;
        this.bestN = N;
        this.bestM = m;
        this.compute(N, m);
    }

    /** gcd */
    public static long gcdLong(long a, long b) {
        if (a < 0) a = -a;
        if (b < 0) b = -b;
        while (b != 0) {
            long t = a % b;
            a = b;
            b = t;
        }
        return a;
    }

    /** 根据确定的(N',m')计算l,j,q,p */
    private void compute(int Ncur, int mcur) {
        long t = gcdLong(Ncur, K);

        this.l = (int)(Ncur / t);
        this.j = (int)(K / t);

        this.q = (int)gcdLong(mcur, Ncur * mcur / K);

        this.p = Ncur * mcur /(K*q);
    }

    /**
     * 在满足 q>=10 且 N*m/K 为整数的条件下最大化 N*m/K
     */
    private void searchBestParameters() {
        int bestScore = -1;
        int bestLocalN = N;
        int bestLocalM = m;

        for (int Ncur = N; Ncur >= 1; Ncur--) {
            long t = gcdLong(Ncur, K);
            int lcur = (int)(Ncur / t);

            for (int mcur = m - 5; mcur <= m + 5; mcur++) {
                if (mcur <= 0) continue;

                // 保证 N*m/K 是整数
                if ((Ncur * mcur) % K != 0) continue;

                // q >= 10
                int qcur = (int)gcdLong(mcur, Ncur * mcur / K);;
                if (qcur < 10) continue;

                // 构造目标值（已保证是整数）
                int scoreCur = (Ncur * mcur) / K;

                if (scoreCur > bestScore) {
                    bestScore = scoreCur;
                    bestLocalN = Ncur;
                    bestLocalM = mcur;
                }
            }
        }

        this.bestN = bestLocalN;
        this.bestM = bestLocalM;
        this.score = bestScore;

        compute(bestN, bestM);
    }

    public int getBestN() { return bestN; }
    public int getBestM() { return bestM; }
    public int getl() { return l; }
    public int getj() { return j; }
    public int getq() { return q; }
    public int getp() { return p; }
    public int getScore() { return score; }
    public int getReadTime() {return bestN / l;}

    public static void main(String[] args) {
        ParameterHandle ph = new ParameterHandle(50, 30, 30);

        System.out.println("Best N = " + ph.getBestN());
        System.out.println("Best m = " + ph.getBestM());
        System.out.println("l = " + ph.getl());
        System.out.println("j = " + ph.getj());
        System.out.println("q = " + ph.getq());
        System.out.println("p = " + ph.getp());
        System.out.println("Score N*m/K = " + ph.getScore());
    }
}
