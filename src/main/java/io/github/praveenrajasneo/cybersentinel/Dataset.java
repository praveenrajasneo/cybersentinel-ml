package io.github.praveenrajasneo.cybersentinel;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Strict numeric CSV schema. No identifiers, packet payloads, or live capture. */
public final class Dataset {
    public static final String[] FEATURES = {"duration_ms", "packets", "bytes", "failed_logins", "unique_ports", "syn_ratio"};
    public static final double[] MAX = {600000, 1000000, 1000000000, 10000, 65535, 1};
    public static final String HEADER = String.join(",", FEATURES) + ",label";
    public record Row(double[] x, int label) {
        public Row { validate(x); x = x.clone(); if (label != 0 && label != 1) throw new IllegalArgumentException("Label must be 0 or 1"); }
        @Override public double[] x() { return x.clone(); }
    }
    public record Split(List<Row> train, List<Row> validation, List<Row> test) {}
    private Dataset() {}

    public static void validate(double[] x) {
        if (x.length != FEATURES.length) throw new IllegalArgumentException("Expected six features");
        for (int j = 0; j < x.length; j++) {
            if (!Double.isFinite(x[j]) || x[j] < 0 || x[j] > MAX[j])
                throw new IllegalArgumentException(FEATURES[j] + " must be finite and between 0 and " + MAX[j]);
            if (j >= 1 && j <= 4 && x[j] != Math.rint(x[j]))
                throw new IllegalArgumentException(FEATURES[j] + " must be a whole number");
        }
    }

    public static List<Row> load(Path path) throws IOException {
        var lines = Files.readAllLines(path);
        if (lines.isEmpty() || !lines.getFirst().equals(HEADER)) throw new IllegalArgumentException("Unexpected CSV header");
        List<Row> rows = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) continue;
            String[] fields = lines.get(i).split(",", -1);
            if (fields.length != FEATURES.length + 1) throw new IllegalArgumentException("Wrong field count at line " + (i + 1));
            try {
                double[] x = new double[FEATURES.length];
                for (int j = 0; j < x.length; j++) x[j] = Double.parseDouble(fields[j]);
                rows.add(new Row(x, Integer.parseInt(fields[6])));
            } catch (IllegalArgumentException e) { throw new IllegalArgumentException("Invalid CSV line " + (i + 1) + ": " + e.getMessage(), e); }
        }
        if (rows.size() < 30) throw new IllegalArgumentException("At least 30 labeled rows required");
        return List.copyOf(rows);
    }

    /** Stratified deterministic 60/20/20 split. Test labels never select parameters. */
    public static Split split(List<Row> rows, long seed) {
        List<Row> train = new ArrayList<>(), validation = new ArrayList<>(), test = new ArrayList<>();
        for (int label = 0; label <= 1; label++) {
            List<Row> group = new ArrayList<>();
            for (Row row : rows) if (row.label() == label) group.add(row);
            if (group.size() < 10) throw new IllegalArgumentException("Each class needs at least 10 rows");
            Collections.shuffle(group, new Random(seed + label));
            int a = group.size() * 60 / 100, b = group.size() * 80 / 100;
            train.addAll(group.subList(0, a)); validation.addAll(group.subList(a, b)); test.addAll(group.subList(b, group.size()));
        }
        return new Split(List.copyOf(train), List.copyOf(validation), List.copyOf(test));
    }
}
