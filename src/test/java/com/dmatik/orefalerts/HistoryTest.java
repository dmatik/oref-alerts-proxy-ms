package com.dmatik.orefalerts;

import com.dmatik.orefalerts.controller.OrefAlertsController;
import com.dmatik.orefalerts.entity.HistoryItem;
import com.dmatik.orefalerts.entity.HistoryResponse;
import com.dmatik.orefalerts.service.OrefAlertsService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.util.ResourceUtils;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

@SpringBootTest
@ContextConfiguration(classes = SpringTestConfig.class)
public class HistoryTest {

    @Autowired
    private OrefAlertsService orefAlertsService;

    @Autowired
    private OrefAlertsController orefAlertsController;

    @Autowired
    @Qualifier("restClientHistoryBuilder")
    private RestClient.Builder restClientHistoryBuilder;

    private MockRestServiceServer mockServer;

    @BeforeEach
    public void init() {

        mockServer = MockRestServiceServer.createServer(restClientHistoryBuilder);
    }

    @Test
    public void history_successfulFlow() throws URISyntaxException, IOException {

        // External REST URL to be mocked
        String url = "https://www.oref.org.il/warningMessages/alert/History/AlertsHistory.json";
        String mockPath = "src/test/mocks/history.json";

        // Create expected object
        List<HistoryItem> history = List.of(
                new HistoryItem("2024-07-03 17:26:52", "ירי רקטות וטילים", "בטחה", 1),
                new HistoryItem("2024-07-03 17:26:52", "ירי רקטות וטילים", "גילת", 1)
        );
        HistoryResponse historyResponseExpected = new HistoryResponse(history);

        // Read Mock from file
        Path path = ResourceUtils.getFile(mockPath).toPath();
        String historyMock = Files.readString(path, StandardCharsets.UTF_8);

        mockServer.expect(ExpectedCount.once(),
                requestTo(new URI(url)))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/156.0.0.0 Safari/537.36"))
                .andExpect(header("referer", "https://www.oref.org.il/heb/alerts-history"))
                .andExpect(header("X-Requested-With", "XMLHttpRequest"))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(historyMock)
                );

        // Executing and asserting
        HistoryResponse historyResponse = orefAlertsService.getHistory();
        mockServer.verify();
        Assertions.assertEquals(historyResponseExpected, historyResponse);
    }

    @Test
    public void history_emptyResponse() throws URISyntaxException {

        // External REST URL to be mocked
        String url = "https://www.oref.org.il/warningMessages/alert/History/AlertsHistory.json";

        // Create expected object
        HistoryResponse historyResponseExpected = new HistoryResponse(List.of());

        mockServer.expect(ExpectedCount.once(),
                requestTo(new URI(url)))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("")
                );

        // Executing and asserting
        HistoryResponse historyResponse = orefAlertsService.getHistory();
        mockServer.verify();
        Assertions.assertEquals(historyResponseExpected, historyResponse);
    }

    @Test
    public void  history_httpNotFound() throws URISyntaxException {

        // External REST URL to be mocked
        String url = "https://www.oref.org.il/warningMessages/alert/History/AlertsHistory.json";

        // Create expected object
        HistoryResponse historyResponseExpected = new HistoryResponse(List.of());

        this.mockServer
                .expect(ExpectedCount.once(), requestTo(url))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        // Executing and asserting
        HistoryResponse historyResponse = orefAlertsService.getHistory();
        mockServer.verify();
        Assertions.assertEquals(historyResponseExpected, historyResponse);
    }

    @Test
    public void  history_httpServerError() throws URISyntaxException {

        // External REST URL to be mocked
        String url = "https://www.oref.org.il/warningMessages/alert/History/AlertsHistory.json";

        // Create expected object
        HistoryResponse historyResponseExpected = new HistoryResponse(List.of());

        this.mockServer
                .expect(ExpectedCount.once(), requestTo(url))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        // Executing and asserting
        HistoryResponse historyResponse = orefAlertsService.getHistory();
        mockServer.verify();
        Assertions.assertEquals(historyResponseExpected, historyResponse);
    }

    @Test
    public void history_controllerSuccessfulFlow() throws URISyntaxException, IOException {

        // External REST URL to be mocked
        String url = "https://www.oref.org.il/warningMessages/alert/History/AlertsHistory.json";
        String mockPath = "src/test/mocks/history.json";

        // Create expected object
        List<HistoryItem> history = List.of(
                new HistoryItem("2024-07-03 17:26:52", "ירי רקטות וטילים", "בטחה", 1),
                new HistoryItem("2024-07-03 17:26:52", "ירי רקטות וטילים", "גילת", 1)
        );
        HistoryResponse historyResponseExpected = new HistoryResponse(history);

        // Read Mock from file
        Path path = ResourceUtils.getFile(mockPath).toPath();
        String historyMock = Files.readString(path, StandardCharsets.UTF_8);

        mockServer.expect(ExpectedCount.once(),
                requestTo(new URI(url)))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/156.0.0.0 Safari/537.36"))
                .andExpect(header("referer", "https://www.oref.org.il/heb/alerts-history"))
                .andExpect(header("X-Requested-With", "XMLHttpRequest"))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(historyMock)
                );

        // Executing and asserting
        HistoryResponse historyResponse = orefAlertsController.getHistory();
        mockServer.verify();
        Assertions.assertEquals(historyResponseExpected, historyResponse);
    }

    @Test
    public void history_emptyJsonArray() throws URISyntaxException {
        String url = "https://www.oref.org.il/warningMessages/alert/History/AlertsHistory.json";
        HistoryResponse expected = new HistoryResponse(List.of());

        mockServer.expect(ExpectedCount.once(), requestTo(url))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("[]"));

        HistoryResponse actual = orefAlertsService.getHistory();
        mockServer.verify();
        Assertions.assertEquals(expected, actual);
    }

    @Test
    public void history_malformedJson() throws URISyntaxException {
        String url = "https://www.oref.org.il/warningMessages/alert/History/AlertsHistory.json";
        HistoryResponse expected = new HistoryResponse(List.of());

        mockServer.expect(ExpectedCount.once(), requestTo(url))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("[malformed json"));

        HistoryResponse actual = orefAlertsService.getHistory();
        mockServer.verify();
        Assertions.assertEquals(expected, actual);
    }

    @Test
    public void history_dirtyBomPayload() throws URISyntaxException, IOException {
        String url = "https://www.oref.org.il/warningMessages/alert/History/AlertsHistory.json";
        Path path = ResourceUtils.getFile("src/test/mocks/history.json").toPath();
        String dirtyMock = "\uFEFF\r\n\t" + Files.readString(path, StandardCharsets.UTF_8);

        List<HistoryItem> history = List.of(
                new HistoryItem("2024-07-03 17:26:52", "ירי רקטות וטילים", "בטחה", 1),
                new HistoryItem("2024-07-03 17:26:52", "ירי רקטות וטילים", "גילת", 1)
        );
        HistoryResponse expected = new HistoryResponse(history);

        mockServer.expect(ExpectedCount.once(), requestTo(url))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(dirtyMock));

        HistoryResponse actual = orefAlertsService.getHistory();
        mockServer.verify();
        Assertions.assertEquals(expected, actual);
    }

    @ParameterizedTest
    @ValueSource(strings = {"text/plain;charset=utf-8", "application/octet-stream"})
    public void history_nonJsonContentType_returnsHistory(String contentType) throws URISyntaxException, IOException {
        String url = "https://www.oref.org.il/warningMessages/alert/History/AlertsHistory.json";
        byte[] historyMock = Files.readAllBytes(ResourceUtils.getFile("src/test/mocks/history.json").toPath());

        HistoryResponse expected = new HistoryResponse(List.of(
                new HistoryItem("2024-07-03 17:26:52", "ירי רקטות וטילים", "בטחה", 1),
                new HistoryItem("2024-07-03 17:26:52", "ירי רקטות וטילים", "גילת", 1)
        ));

        mockServer.expect(ExpectedCount.once(), requestTo(url))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.parseMediaType(contentType))
                        .body(historyMock));

        HistoryResponse actual = orefAlertsService.getHistory();
        mockServer.verify();
        Assertions.assertEquals(expected, actual);
    }
}
