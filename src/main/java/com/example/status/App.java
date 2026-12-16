package com.example.status;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

public class App {
    private static final Gson GSON = new Gson();

    public static String buildStatusJson() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("service", "java-status-service");
        payload.put("status", "UP");
        payload.put("version", "1.0.0");
        payload.put("timestamp", Instant.now().toString());
        return GSON.toJson(payload);
    }

    private static void handleRequest(HttpExchange exchange) throws IOException {
        byte[] response = buildStatusJson().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(200, response.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(response);
        }
    }

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", App::handleRequest);
        server.createContext("/health", App::handleRequest);
        server.start();
        System.out.println("Server started on port " + port);
    }
}