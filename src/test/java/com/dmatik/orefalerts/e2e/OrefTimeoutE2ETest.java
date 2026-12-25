package com.dmatik.orefalerts.e2e;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * An Oref server that accepts the connection but never finishes answering must end in the usual quiet response.
 */
@Tag("e2e")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OrefTimeoutE2ETest {

    // Far above the configured timeout, so it is reached only when the request really hangs.
    private static final Duration HANG_LIMIT = Duration.ofSeconds(10);

    private static StalledServer stalledServer;

    @LocalServerPort
    private int port;

    @BeforeAll
    static void startServer() throws IOException {
        stalledServer = new StalledServer();
    }

    @AfterAll
    static void stopServer() throws IOException {
        if (stalledServer != null) {
            stalledServer.close();
        }
    }

    @DynamicPropertySource
    static void configureUpstream(DynamicPropertyRegistry registry) {
        registry.add("oref.url.current", () -> stalledServer.url());
        registry.add("oref.url.history", () -> stalledServer.url());
        registry.add("oref.timeout.read", () -> "500ms");
    }

    private ResponseEntity<String> httpGet(String path) {
        return assertTimeoutPreemptively(HANG_LIMIT, () -> RestClient.create("http://127.0.0.1:" + port)
                .get()
                .uri(path)
                .retrieve()
                .toEntity(String.class));
    }

    @ParameterizedTest
    @EnumSource(StalledServer.Stall.class)
    void currentEndpoint_upstreamStalls_returnsNoAlert(StalledServer.Stall stall) {
        stalledServer.stallAt(stall);

        ResponseEntity<String> response = httpGet("/current");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("{\"alert\":false,\"current\":{\"id\":\"\",\"cat\":\"\",\"title\":\"\",\"data\":null,\"desc\":\"\"}}",
                response.getBody());
    }

    @ParameterizedTest
    @EnumSource(StalledServer.Stall.class)
    void historyEndpoint_upstreamStalls_returnsEmptyHistory(StalledServer.Stall stall) {
        stalledServer.stallAt(stall);

        ResponseEntity<String> response = httpGet("/history");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("{\"history\":[]}", response.getBody());
    }
}
