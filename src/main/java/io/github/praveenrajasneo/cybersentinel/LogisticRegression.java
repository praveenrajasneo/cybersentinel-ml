package io.github.praveenrajasneo.cybersentinel;

import java.util.List;

/** Batch gradient descent, log1p features, train-only standardization, and L2 penalty. */
public final class LogisticRegression {
    private final double[] mean, scale, weights;
    private final double bias;
    private LogisticRegression(double[] mean, double[] scale, double[] weights, double bias) {
        this.mean = mean.clone(); this.scale = scale.clone(); this.weights = weights.clone(); this.bias = bias;
    }
    public static double sigmoid(double z) {
        if (z >= 0) return 1 / (1 + Math.exp(-z));
        double e = Math.exp(z); return e / (1 + e);
    }
    public static LogisticRegression fit(List<Dataset.Row> rows, int epochs, double rate, double lambda) {
        if (rows.isEmpty() || epochs < 1 || !Double.isFinite(rate) || rate <= 0 || !Double.isFinite(lambda) || lambda < 0)
            throw new IllegalArgumentException("Invalid training configuration");
        int d = Dataset.FEATURES.length, n = rows.size();
        double[] mean = new double[d], scale = new double[d], w = new double[d];
        double[][] z = new double[n][d];
        for (int i = 0; i < n; i++) {
            double[] x = rows.get(i).x();
            for (int j = 0; j < d; j++) { z[i][j] = Math.log1p(x[j]); mean[j] += z[i][j] / n; }
        }
        for (double[] row : z) for (int j = 0; j < d; j++) scale[j] += Math.pow(row[j] - mean[j], 2) / n;
        for (int j = 0; j < d; j++) scale[j] = scale[j] < 1e-12 ? 1 : Math.sqrt(scale[j]);
        for (double[] row : z) for (int j = 0; j < d; j++) row[j] = (row[j] - mean[j]) / scale[j];
        double b = 0;
        for (int epoch = 0; epoch < epochs; epoch++) {
            double[] gradient = new double[d]; double gb = 0;
            for (int i = 0; i < n; i++) {
                double score = b;
                for (int j = 0; j < d; j++) score += w[j] * z[i][j];
                double error = sigmoid(score) - rows.get(i).label();
                gb += error / n;
                for (int j = 0; j < d; j++) gradient[j] += error * z[i][j] / n;
            }
            b -= rate * gb;
            for (int j = 0; j < d; j++) w[j] -= rate * (gradient[j] + lambda * w[j]);
        }
        return new LogisticRegression(mean, scale, w, b);
    }
    public double[] contributions(double[] x) {
        Dataset.validate(x);
        double[] terms = new double[x.length];
        for (int j = 0; j < x.length; j++) terms[j] = weights[j] * (Math.log1p(x[j]) - mean[j]) / scale[j];
        return terms;
    }
    public double probability(double[] x) {
        double score = bias;
        for (double term : contributions(x)) score += term;
        return sigmoid(score);
    }
    public double bias() { return bias; }
}
