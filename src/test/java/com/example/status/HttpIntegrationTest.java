package com.example.status;

import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class HttpIntegrationTest {
    private static HttpServer server;
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    @BeforeAll
    static void start() throws Exception {
        server = App.start(new InetSocketAddress("127.0.0.1", 0));
    }

    @AfterAll
    static void stop() {
        if (server != null) server.stop(0);
    }

    private HttpResponse<String> send(String method, String path) throws Exception {
        URI uri = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path);
        var req = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(5))
                .method(method, HttpRequest.BodyPublishers.noBody()).build();
        return CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void healthIsJson() throws Exception {
        var res = send("GET", "/health");
        assertEquals(200, res.statusCode());
        assertTrue(res.headers().firstValue("Content-Type").orElseThrow().startsWith("application/json"));
        assertEquals("UP", JsonParser.parseString(res.body()).getAsJsonObject().get("status").getAsString());
    }

    @Test
    void rejectsUnknownRoute() throws Exception {
        assertEquals(404, send("GET", "/health/extra").statusCode());
    }

    @Test
    void rejectsWrite() throws Exception {
        var res = send("POST", "/");
        assertEquals(405, res.statusCode());
        assertEquals("GET", res.headers().firstValue("Allow").orElseThrow());
    }

    @Test
    void rejectsInvalidVersion() throws Exception {
        assertEquals(400, send("GET", "/health?expected=abc").statusCode());
    }

    @Test
    void distinguishesOutdatedRelease() throws Exception {
        assertEquals(409, send("GET", "/health?expected=1.0.0").statusCode());
        assertEquals(200, send("GET", "/health?expected=1.1.0").statusCode());
    }
}
