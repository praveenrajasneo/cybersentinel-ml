package io.github.praveenrajasneo.cybersentinel;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Local read-only inference API. Does not collect traffic, persist input, or expose CORS. */
public final class Dashboard {
    private Dashboard() {}
    public static HttpServer start(Experiment experiment, Path htmlPath, int port) throws IOException {
        byte[] html = Files.readAllBytes(htmlPath);
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 16);
        server.createContext("/", exchange -> {
            try {
                String expectedHost = "127.0.0.1:" + server.getAddress().getPort();
                if (!expectedHost.equals(exchange.getRequestHeaders().getFirst("Host"))) {
                    send(exchange, 403, "application/json", "{\"error\":\"Invalid host\"}"); return;
                }
                if (!exchange.getRequestMethod().equals("GET")) {
                    exchange.getResponseHeaders().set("Allow", "GET");
                    send(exchange, 405, "application/json", "{\"error\":\"GET required\"}"); return;
                }
                String path = exchange.getRequestURI().getPath();
                switch (path) {
                    case "/" -> send(exchange, 200, "text/html", new String(html, StandardCharsets.UTF_8));
                    case "/api/metrics" -> send(exchange, 200, "application/json", experiment.json());
                    case "/api/predict" -> {
                        Map<String, String> query = query(exchange.getRequestURI().getRawQuery());
                        if (query.size() != Dataset.FEATURES.length) throw new IllegalArgumentException();
                        double[] x = new double[Dataset.FEATURES.length];
                        for (int j = 0; j < x.length; j++) x[j] = Double.parseDouble(Objects.requireNonNull(query.get(Dataset.FEATURES[j])));
                        send(exchange, 200, "application/json", experiment.predictJson(x));
                    }
                    default -> send(exchange, 404, "application/json", "{\"error\":\"Not found\"}");
                }
            } catch (IllegalArgumentException | NullPointerException e) {
                send(exchange, 400, "application/json", "{\"error\":\"Provide all six numeric features within the documented bounds\"}");
            } finally { exchange.close(); }
        });
        server.start(); return server;
    }
    private static Map<String, String> query(String raw) {
        if (raw == null || raw.length() > 2048) throw new IllegalArgumentException();
        Map<String, String> values = new HashMap<>();
        for (String pair : raw.split("&", -1)) {
            String[] parts = pair.split("=", -1);
            if (parts.length != 2) throw new IllegalArgumentException();
            String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            if (values.put(key, URLDecoder.decode(parts[1], StandardCharsets.UTF_8)) != null) throw new IllegalArgumentException();
        }
        return values;
    }
    private static void send(HttpExchange exchange, int status, String type, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        var headers = exchange.getResponseHeaders();
        headers.set("Content-Type", type + "; charset=utf-8");
        headers.set("Cache-Control", "no-store");
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("Content-Security-Policy", "default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; connect-src 'self'; base-uri 'none'; frame-ancestors 'none'; form-action 'none'");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
