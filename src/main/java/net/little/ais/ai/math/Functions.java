package net.little.ais.ai.math;

public final class Functions {

    public static float ADD(float a , float b) { return a+b; }
    public static float SUB(float a , float b) { return a-b; }
    public static float MUL(float a , float b) { return a*b; }
    public static float DIV(float a , float b) { return a/b; }

    public static float SIG(float x) { return (float) (1f/(1f + Math.exp(-x))); }
    public static float RELU(float x) { return Math.max(x, 0f); }
    public static float TANH(float x) { return (float) ((Math.exp(2f*x)-1f) / (Math.exp(2f*x)+1f)); }

    public static float SIGD(float y) { return 1f - y; }
    public static float RELUD(float x) { return x > 0 ? 1f : 0f; }
    public static float TANHD(float y) { return 1f - y*y; }

    private static BatchMatrix softmaxBatch(BatchMatrix m) {
        return m.iterMatrixSelf(Functions::softmaxMatrix);
    }

    private static Matrix softmaxMatrix(Matrix m) {
        float max = m.max();
        float sum = m.iterateSelf(x -> (float) Math.exp(x - max)).sum();
        return m.iterateSelf(x -> x/sum);
    }

    public static Matrix softmax(Matrix m) {
        return m instanceof BatchMatrix bm ? softmaxBatch(bm) : softmaxMatrix(m);
    }

}
