package com.example.saba.maintenance.client;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class ParkingClientHttpTest {
    @Test void forwardsTokenAndValidatesIdentity() throws Exception {
        var response = new AtomicReference<>("{\"id\":8,\"parkingId\":5,\"name\":\"Barrera\"}");
        var status = new java.util.concurrent.atomic.AtomicInteger(200);
        var received = new AtomicReference<String>();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            received.set(exchange.getRequestURI() + " " + exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] bytes = response.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status.get(), bytes.length);
            exchange.getResponseBody().write(bytes); exchange.close();
        });
        server.start();
        try {
            var jwt = Jwt.withTokenValue("access-example").header("alg", "RS256").claim("sub", "test").build();
            SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
            var client = new ParkingClientImpl("http://127.0.0.1:" + server.getAddress().getPort());
            assertEquals(8L, client.findActiveEquipment(5, 8).orElseThrow().id());
            assertEquals("/api/parking/5/services/8 Bearer access-example", received.get());
            response.set("{\"id\":8,\"parkingId\":6,\"name\":\"Barrera\"}");
            assertEquals(502, assertThrows(ResponseStatusException.class, () -> client.findActiveEquipment(5, 8)).getStatusCode().value());
            response.set("[{\"id\":8,\"parkingId\":5,\"name\":\"Barrera\"}]");
            assertEquals("Barrera", client.listActiveEquipment(5).get(8L).name());
            assertEquals("/api/parking/5/services Bearer access-example", received.get());
            response.set("[{\"id\":8,\"parkingId\":6,\"name\":\"Barrera\"}]");
            assertEquals(502, assertThrows(ResponseStatusException.class, () -> client.listActiveEquipment(5)).getStatusCode().value());
            status.set(404);
            assertTrue(client.findActiveEquipment(5, 8).isEmpty());
            status.set(503);
            assertEquals(503, assertThrows(ResponseStatusException.class, () -> client.findActiveEquipment(5, 8)).getStatusCode().value());
        } finally { SecurityContextHolder.clearContext(); server.stop(0); }
    }
    @Test void refusesMissingJwt() {
        SecurityContextHolder.clearContext();
        var client = new ParkingClientImpl("http://127.0.0.1:1");
        assertEquals(401, assertThrows(ResponseStatusException.class, () -> client.findActiveEquipment(5, 8)).getStatusCode().value());
    }
}
