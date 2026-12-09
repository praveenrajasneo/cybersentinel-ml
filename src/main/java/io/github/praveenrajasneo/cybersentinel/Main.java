package io.github.praveenrajasneo.cybersentinel;

import java.nio.file.Path;

public final class Main {
    private Main() {}
    public static void main(String[] args) throws Exception {
        String command = args.length == 0 ? "evaluate" : args[0];
        if (!command.equals("evaluate") && !command.equals("serve") && !command.equals("predict"))
            throw new IllegalArgumentException("Usage: evaluate [csv] | serve [port] | predict <six comma-separated features>");
        var experiment = Experiment.run(Path.of(command.equals("evaluate") && args.length > 1 ? args[1] : "data/traffic.csv"));
        switch (command) {
            case "evaluate" -> System.out.println(experiment.json());
            case "predict" -> {
                if (args.length != 2) throw new IllegalArgumentException("predict requires six comma-separated feature values");
                String[] values = args[1].split(",", -1);
                double[] x = new double[values.length];
                for (int j = 0; j < x.length; j++) x[j] = Double.parseDouble(values[j]);
                System.out.println(experiment.predictJson(x));
            }
            case "serve" -> {
                int port = args.length > 1 ? Integer.parseInt(args[1]) : 8080;
                if (port < 1024 || port > 65535) throw new IllegalArgumentException("Port must be 1024..65535");
                var server = Dashboard.start(experiment, Path.of("web/index.html"), port);
                Runtime.getRuntime().addShutdownHook(new Thread(() -> server.stop(0)));
                System.out.println("CyberSentinel ML: http://127.0.0.1:" + port + " (Ctrl+C to stop)");
            }
            default -> throw new AssertionError();
        }
    }
}
