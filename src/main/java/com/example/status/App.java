package com.example.status;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

public final class App {
    private static final Gson JSON = new Gson();
    static final String VERSION = "1.1.0";

    private App() {}

    public static String buildStatusJson() {
        return JSON.toJson(Map.of("service", "java-status-service", "status", "UP",
                "version", VERSION, "timestamp", Instant.now().toString()));
    }

    private static void reply(HttpExchange exchange, int code, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        boolean head = "HEAD".equals(exchange.getRequestMethod());
        exchange.sendResponseHeaders(code, head ? -1 : body.length);
        try (var stream = exchange.getResponseBody()) {
            if (!head) stream.write(body);
        }
    }

    private static void handleRequest(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String query = exchange.getRequestURI().getRawQuery();
        if (!path.equals("/") && !path.equals("/health")) {
            reply(exchange, 404, JSON.toJson(Map.of("error", "NOT_FOUND")));
        } else if (!"GET".equals(exchange.getRequestMethod())) {
            exchange.getResponseHeaders().set("Allow", "GET");
            reply(exchange, 405, JSON.toJson(Map.of("error", "METHOD_NOT_ALLOWED")));
        } else if (path.equals("/health") && query != null) {
            if (!query.matches("expected=[0-9]{1,9}([.][0-9]{1,9}){2}")) {
                reply(exchange, 400, JSON.toJson(Map.of("error", "INVALID_VERSION")));
            } else if (!query.equals("expected=" + VERSION)) {
                reply(exchange, 409, JSON.toJson(Map.of("error", "VERSION_MISMATCH",
                        "actual", VERSION)));
            } else {
                reply(exchange, 200, buildStatusJson());
            }
        } else {
            reply(exchange, 200, buildStatusJson());
        }
    }

    static HttpServer start(InetSocketAddress address) throws IOException {
        HttpServer server = HttpServer.create(address, 0);
        server.createContext("/", App::handleRequest);
        server.start();
        return server;
    }

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        String bind = System.getenv().getOrDefault("BIND_ADDRESS", "0.0.0.0");
        var server = start(new InetSocketAddress(bind, port));
        System.out.println("Server started on port " + server.getAddress().getPort());
    }
}
