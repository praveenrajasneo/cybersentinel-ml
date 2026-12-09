package io.github.praveenrajasneo.cybersentinel;

import java.util.List;
import java.util.Locale;

public record Evaluation(int tp, int tn, int fp, int fn, double logLoss) {
    public static Evaluation measure(LogisticRegression model, List<Dataset.Row> rows, double threshold) {
        int tp = 0, tn = 0, fp = 0, fn = 0; double loss = 0;
        for (Dataset.Row row : rows) {
            double p = model.probability(row.x()); boolean predicted = p >= threshold;
            if (row.label() == 1) { if (predicted) tp++; else fn++; }
            else { if (predicted) fp++; else tn++; }
            p = Math.clamp(p, 1e-15, 1 - 1e-15);
            loss -= row.label() * Math.log(p) + (1 - row.label()) * Math.log(1 - p);
        }
        return new Evaluation(tp, tn, fp, fn, loss / rows.size());
    }
    public double accuracy() { return ratio(tp + tn, tp + tn + fp + fn); }
    public double precision() { return ratio(tp, tp + fp); }
    public double recall() { return ratio(tp, tp + fn); }
    public double f1() { return ratio(2 * tp, 2 * tp + fp + fn); }
    public double falsePositiveRate() { return ratio(fp, fp + tn); }
    private static double ratio(int a, int b) { return b == 0 ? 0 : (double) a / b; }
    public String json() {
        return String.format(Locale.ROOT, "{\"tp\":%d,\"tn\":%d,\"fp\":%d,\"fn\":%d,\"accuracy\":%.6f,\"precision\":%.6f,\"recall\":%.6f,\"f1\":%.6f,\"falsePositiveRate\":%.6f,\"logLoss\":%.6f}", tp, tn, fp, fn, accuracy(), precision(), recall(), f1(), falsePositiveRate(), logLoss);
    }
}
