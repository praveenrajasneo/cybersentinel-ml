import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Run from repository root: java tools/GenerateData.java */
public class GenerateData {
    public static void main(String[] args) throws Exception {
        Random random = new Random(2026);
        var csv = new StringBuilder("duration_ms,packets,bytes,failed_logins,unique_ports,syn_ratio,label\n");
        for (int i = 0; i < 2400; i++) {
            double duration = Math.min(600000, Math.exp(7 + random.nextGaussian() * 1.4));
            int packets = (int) Math.min(1000000, Math.max(1, Math.exp(4.6 + random.nextGaussian() * 1.1)));
            long bytes = Math.min(1000000000L, Math.round(packets * Math.exp(5.8 + random.nextGaussian() * .5)));
            int failed = random.nextDouble() < .62 ? 0 : random.nextInt(21);
            int ports = random.nextDouble() < .70 ? 1 + random.nextInt(5) : 6 + random.nextInt(195);
            double syn = random.nextDouble();
            // Deliberately overlapping probabilistic labels, not real attack ground truth.
            double logit = -4.1 + 1.15 * Math.log1p(failed) + .85 * Math.log1p(ports)
                + 3.2 * Math.log1p(syn) - .10 * Math.log1p(bytes);
            int label = random.nextDouble() < 1 / (1 + Math.exp(-logit)) ? 1 : 0;
            csv.append(String.format(Locale.ROOT, "%.3f,%d,%d,%d,%d,%.6f,%d%n", duration, packets, bytes, failed, ports, syn, label));
        }
        Files.createDirectories(Path.of("data"));
        Files.writeString(Path.of("data/traffic.csv"), csv.toString().replace("\r\n", "\n"), StandardCharsets.UTF_8);
        System.out.println("Generated 2400 synthetic rows with seed 2026.");
    }
}
