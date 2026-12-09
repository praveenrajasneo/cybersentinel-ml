package io.github.praveenrajasneo.cybersentinel;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

public record Experiment(LogisticRegression model, double threshold, Dataset.Split split, Evaluation test) {
    public static Experiment run(Path csv) throws IOException {
        var split = Dataset.split(Dataset.load(csv), 42);
        var model = LogisticRegression.fit(split.train(), 1800, 0.08, 0.01);
        double threshold = 0.5;
        double bestF1 = -1;
        // Fixed candidate grid. Ties favor the first (lower) threshold, hence recall.
        for (int k = 20; k <= 80; k++) {
            double candidate = k / 100.0;
            double f1 = Evaluation.measure(model, split.validation(), candidate).f1();
            if (f1 > bestF1) { bestF1 = f1; threshold = candidate; }
        }
        return new Experiment(model, threshold, split, Evaluation.measure(model, split.test(), threshold));
    }
    public String json() {
        long positives = split.test().stream().filter(r -> r.label() == 1).count();
        double majority = Math.max(positives, split.test().size() - positives) / (double) split.test().size();
        return String.format(Locale.ROOT, "{\"dataset\":\"synthetic educational traffic\",\"seed\":42,\"trainRows\":%d,\"validationRows\":%d,\"testRows\":%d,\"threshold\":%.2f,\"majorityBaselineAccuracy\":%.6f,\"test\":%s}", split.train().size(), split.validation().size(), split.test().size(), threshold, majority, test.json());
    }
    public String predictJson(double[] x) {
        double probability = model.probability(x); double[] terms = model.contributions(x);
        var json = new StringBuilder(String.format(Locale.ROOT, "{\"suspicious\":%s,\"score\":%.6f,\"threshold\":%.2f,\"bias\":%.6f,\"contributions\":{", probability >= threshold, probability, threshold, model.bias()));
        for (int j = 0; j < terms.length; j++) {
            if (j > 0) json.append(',');
            json.append(String.format(Locale.ROOT, "\"%s\":%.6f", Dataset.FEATURES[j], terms[j]));
        }
        return json.append("}}").toString();
    }
}
