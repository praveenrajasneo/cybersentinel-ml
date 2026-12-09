package io.github.praveenrajasneo.cybersentinel;

import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.util.*;

/** Dependency-free regression tests; invoked by run scripts and Maven test phase. */
public final class TestSuite {
    private static int assertions;
    private static void check(boolean value, String message) {
        assertions++; if (!value) throw new AssertionError(message);
    }
    private static void rejects(Runnable action) {
        try { action.run(); } catch (IllegalArgumentException e) { assertions++; return; }
        throw new AssertionError("Expected invalid input to be rejected");
    }
    public static void main(String[] args) throws Exception {
        Path root = args.length == 0 ? Path.of(".") : Path.of(args[0]);
        rejects(() -> Dataset.validate(new double[]{1, 2}));
        rejects(() -> Dataset.validate(new double[]{1, 2, 3, -1, 5, .2}));
        rejects(() -> Dataset.validate(new double[]{1, 2, 3, 0, 5, Double.NaN}));
        rejects(() -> Dataset.validate(new double[]{1, 2.5, 3, 0, 5, .2}));
        rejects(() -> Dataset.validate(new double[]{1, 2, 3, 0, 5, 1.1}));
        check(LogisticRegression.sigmoid(-1000) == 0, "Stable negative sigmoid");
        check(LogisticRegression.sigmoid(1000) == 1, "Stable positive sigmoid");

        List<Dataset.Row> rows = Dataset.load(root.resolve("data/traffic.csv"));
        var split = Dataset.split(rows, 42);
        Set<Dataset.Row> identities = Collections.newSetFromMap(new IdentityHashMap<>());
        for (var part : List.of(split.train(), split.validation(), split.test()))
            for (var row : part) check(identities.add(row), "No shared row identity across partitions");
        check(identities.size() == rows.size(), "All rows assigned");
        var again = Dataset.split(rows, 42);
        check(split.train().equals(again.train()) && split.test().equals(again.test()), "Split is deterministic");
        double[] copy = rows.getFirst().x(); copy[0] = -5;
        check(rows.getFirst().x()[0] >= 0, "Row access cannot mutate training inputs");

        // Learn a simple separable relationship, independent of the demo dataset.
        List<Dataset.Row> simple = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            simple.add(new Dataset.Row(new double[]{10, 10, 100, 0, 1, .1}, 0));
            simple.add(new Dataset.Row(new double[]{10, 10, 100, 20, 100, .9}, 1));
        }
        var learned = LogisticRegression.fit(simple, 800, .1, .01);
        check(Evaluation.measure(learned, simple, .5).accuracy() == 1, "Learns separable labels with constant columns");
        check(Double.isFinite(learned.probability(simple.getFirst().x())), "Constant features stay finite");

        var known = new Evaluation(8, 9, 1, 2, .3);
        check(Math.abs(known.precision() - 8.0 / 9) < 1e-12, "Precision formula");
        check(Math.abs(known.recall() - .8) < 1e-12, "Recall formula");
        check(Math.abs(known.f1() - 16.0 / 19) < 1e-12, "F1 formula");
        check(new Evaluation(0, 10, 0, 0, 0).f1() == 0, "Zero-denominator convention");

        var experiment = Experiment.run(root.resolve("data/traffic.csv"));
        double[] sample = {1200, 30, 2400, 10, 50, .8};
        double score = experiment.model().bias();
        for (double term : experiment.model().contributions(sample)) score += term;
        check(Math.abs(LogisticRegression.sigmoid(score) - experiment.model().probability(sample)) < 1e-12, "Explanations reconstruct prediction");
        check(experiment.test().accuracy() > .65, "Synthetic-data regression floor (not a real-world claim)");
        check(experiment.json().equals(Experiment.run(root.resolve("data/traffic.csv")).json()), "Training is reproducible");

        // Refit using only the exposed training partition to check the experiment wiring.
        var refit = LogisticRegression.fit(experiment.split().train(), 1800, .08, .01);
        check(refit.probability(sample) == experiment.model().probability(sample), "Model depends only on train partition");
        // API integration: real HTTP, malformed values, exact routes, methods and headers.
        var server = Dashboard.start(experiment, root.resolve("web/index.html"), 0);
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort();
            var client = HttpClient.newHttpClient();
            var metrics = get(client, base + "/api/metrics");
            check(metrics.statusCode() == 200 && metrics.body().equals(experiment.json()), "Metrics endpoint");
            check(metrics.headers().firstValue("X-Content-Type-Options").orElse("").equals("nosniff"), "Security header");
            String query = "?duration_ms=1200&packets=30&bytes=2400&failed_logins=10&unique_ports=50&syn_ratio=0.8";
            var prediction = get(client, base + "/api/predict" + query);
            check(prediction.statusCode() == 200 && prediction.body().equals(experiment.predictJson(sample)), "API matches model");
            check(get(client, base + "/api/predict").statusCode() == 400, "Missing input");
            check(get(client, base + "/api/predict" + query.replace("syn_ratio=0.8", "syn_ratio=NaN")).statusCode() == 400, "NaN rejected over HTTP");
            check(get(client, base + "/api/predict" + query + "&packets=10").statusCode() == 400, "Duplicate query rejected");
            check(get(client, base + "/api/predict/extra" + query).statusCode() == 404, "Exact API route");
            var post = client.send(HttpRequest.newBuilder(URI.create(base + "/api/metrics")).POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
            check(post.statusCode() == 405, "Unsupported method");
            check(get(client, base + "/").body().contains("CyberSentinel"), "Dashboard served");
        } finally { server.stop(0); }
        System.out.println("PASS: " + assertions + " assertions (ML, data validation, metrics, reproducibility, HTTP)");
    }
    private static HttpResponse<String> get(HttpClient client, String url) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(url)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }
}
