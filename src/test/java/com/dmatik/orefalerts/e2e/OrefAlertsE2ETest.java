package com.dmatik.orefalerts.e2e;

import com.sun.net.httpserver.Headers;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.util.ResourceUtils;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("e2e")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OrefAlertsE2ETest {

    private static OrefStubServer stubServer;

    @LocalServerPort
    private int port;

    @BeforeAll
    static void startStub() throws IOException {
        stubServer = new OrefStubServer();
    }

    @AfterAll
    static void stopStub() {
        if (stubServer != null) {
            stubServer.close();
        }
    }

    @DynamicPropertySource
    static void configureUpstreamUrls(DynamicPropertyRegistry registry) {
        registry.add("oref.url.current", () -> stubServer.currentUrl());
        registry.add("oref.url.history", () -> stubServer.historyUrl());
    }

    private ResponseEntity<String> httpGet(String path) {
        return RestClient.create("http://127.0.0.1:" + port)
                .get()
                .uri(path)
                .retrieve()
                .toEntity(String.class);
    }

    @Test
    void currentEndpoint_activeAlertWithBomAndTextPlain_returnsValidJsonAndSendsHeaders() throws IOException {
        String mockPayload = Files.readString(
                ResourceUtils.getFile("src/test/mocks/alerts.json").toPath(),
                StandardCharsets.UTF_8);
        stubServer.stubCurrent(200, "text/plain; charset=utf-8", "\uFEFF\r\n" + mockPayload);

        ResponseEntity<String> response = httpGet("/current");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getHeaders().getContentType());
        assertTrue(MediaType.APPLICATION_JSON.isCompatibleWith(response.getHeaders().getContentType()));

        JSONObject json = new JSONObject(response.getBody());
        assertTrue(json.getBoolean("alert"));
        JSONObject current = json.getJSONObject("current");
        assertEquals("132944072580000000", current.getString("id"));
        assertEquals("1", current.getString("cat"));
        assertEquals("ירי טילים ורקטות", current.getString("title"));
        assertEquals("היכנסו למרחב המוגן", current.getString("desc"));
        JSONArray data = current.getJSONArray("data");
        assertEquals(2, data.length());
        assertEquals("סעד", data.getString(0));
        assertEquals("אשדוד - יא,יב,טו,יז,מרינה", data.getString(1));

        Headers received = stubServer.lastCurrentHeaders();
        assertNotNull(received);
        assertEquals("https://www.oref.org.il/heb/alerts-history", received.getFirst("Referer"));
        assertEquals("XMLHttpRequest", received.getFirst("X-Requested-With"));
        assertTrue(received.getFirst("User-Agent").contains("Mozilla/5.0"));
    }

    @Test
    void currentEndpoint_emptyUpstreamBody_returnsNoAlert() {
        stubServer.stubCurrent(200, "application/json", "   \r\n");

        ResponseEntity<String> response = httpGet("/current");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JSONObject json = new JSONObject(response.getBody());
        assertFalse(json.getBoolean("alert"));
    }

    @Test
    void currentEndpoint_malformedUpstreamJson_returnsNoAlert() {
        stubServer.stubCurrent(200, "application/json", "{not-json");

        ResponseEntity<String> response = httpGet("/current");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JSONObject json = new JSONObject(response.getBody());
        assertFalse(json.getBoolean("alert"));
    }

    @Test
    void currentEndpoint_wrongUpstreamJsonStructure_returnsNoAlert() {
        stubServer.stubCurrent(200, "application/json", "{\"foo\":\"bar\"}");

        ResponseEntity<String> response = httpGet("/current");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JSONObject json = new JSONObject(response.getBody());
        assertFalse(json.getBoolean("alert"));
    }

    @Test
    void currentEndpoint_upstream404And500_returnGracefulNoAlert() {
        stubServer.stubCurrent(404, "text/plain", "Not Found");
        ResponseEntity<String> notFound = httpGet("/current");
        assertEquals(HttpStatus.OK, notFound.getStatusCode());
        assertFalse(new JSONObject(notFound.getBody()).getBoolean("alert"));

        stubServer.stubCurrent(500, "text/plain", "Server Error");
        ResponseEntity<String> serverError = httpGet("/current");
        assertEquals(HttpStatus.OK, serverError.getStatusCode());
        assertFalse(new JSONObject(serverError.getBody()).getBoolean("alert"));
    }

    @Test
    void historyEndpoint_validHistoryWithBom_returnsValidJsonAndSendsHeaders() throws IOException {
        String mockPayload = Files.readString(
                ResourceUtils.getFile("src/test/mocks/history.json").toPath(),
                StandardCharsets.UTF_8);
        stubServer.stubHistory(200, "application/json; charset=utf-8", "\uFEFF" + mockPayload);

        ResponseEntity<String> response = httpGet("/history");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getHeaders().getContentType());
        assertTrue(MediaType.APPLICATION_JSON.isCompatibleWith(response.getHeaders().getContentType()));

        JSONObject json = new JSONObject(response.getBody());
        JSONArray history = json.getJSONArray("history");
        assertEquals(2, history.length());
        assertEquals("2024-07-03 17:26:52", history.getJSONObject(0).getString("alertDate"));
        assertEquals("ירי רקטות וטילים", history.getJSONObject(0).getString("title"));
        assertEquals("בטחה", history.getJSONObject(0).getString("data"));
        assertEquals(1, history.getJSONObject(0).getInt("category"));
        assertEquals("גילת", history.getJSONObject(1).getString("data"));

        Headers received = stubServer.lastHistoryHeaders();
        assertNotNull(received);
        assertEquals("https://www.oref.org.il/heb/alerts-history", received.getFirst("Referer"));
        assertEquals("XMLHttpRequest", received.getFirst("X-Requested-With"));
        assertTrue(received.getFirst("User-Agent").contains("Mozilla/5.0"));
    }

    @Test
    void historyEndpoint_validHistoryWithBomAndTextPlain_returnsValidJson() throws IOException {
        String mockPayload = Files.readString(
                ResourceUtils.getFile("src/test/mocks/history.json").toPath(),
                StandardCharsets.UTF_8);
        stubServer.stubHistory(200, "text/plain; charset=utf-8", "\uFEFF\r\n" + mockPayload);

        ResponseEntity<String> response = httpGet("/history");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getHeaders().getContentType());
        assertTrue(MediaType.APPLICATION_JSON.isCompatibleWith(response.getHeaders().getContentType()));
        JSONObject expected = new JSONObject().put("history", new JSONArray(mockPayload));
        assertTrue(expected.similar(new JSONObject(response.getBody())), response.getBody());
    }

    @Test
    void historyEndpoint_emptyArrayEmptyBodyMalformedAndErrors_returnEmptyHistory() {
        stubServer.stubHistory(200, "application/json", "[]");
        assertEquals(0, new JSONObject(httpGet("/history").getBody()).getJSONArray("history").length());

        stubServer.stubHistory(200, "application/json", "");
        assertEquals(0, new JSONObject(httpGet("/history").getBody()).getJSONArray("history").length());

        stubServer.stubHistory(200, "application/json", "[bad");
        assertEquals(0, new JSONObject(httpGet("/history").getBody()).getJSONArray("history").length());

        stubServer.stubHistory(404, "text/plain", "Not Found");
        assertEquals(0, new JSONObject(httpGet("/history").getBody()).getJSONArray("history").length());

        stubServer.stubHistory(500, "text/plain", "Error");
        assertEquals(0, new JSONObject(httpGet("/history").getBody()).getJSONArray("history").length());
    }
}
