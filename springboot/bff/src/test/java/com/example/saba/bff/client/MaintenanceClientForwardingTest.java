package com.example.saba.bff.client;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MaintenanceClientForwardingTest {
    @Test void preservesConflictStatusBodyAuthorizationAndRevision() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var seen = new AtomicReference<String>();
        server.createContext("/", exchange -> {
            seen.set(exchange.getRequestMethod() + " " + exchange.getRequestURI() + " "
                    + exchange.getRequestHeaders().getFirst("Authorization") + " "
                    + exchange.getRequestHeaders().getFirst("If-Match"));
            byte[] body = "{\"error\":\"conflict\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(409, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            var client = new MaintenanceClientImpl("http://127.0.0.1:" + server.getAddress().getPort());
            var response = client.transition(10, 30, "complete", "2", "Bearer example");
            assertEquals(409, response.getStatusCode().value());
            assertEquals("{\"error\":\"conflict\"}", response.getBody());
            assertEquals("POST /api/parking/10/maintenances/30/complete Bearer example 2", seen.get());
        } finally { server.stop(0); }
    }
}
