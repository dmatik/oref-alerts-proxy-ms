package com.dmatik.orefalerts.service;

import ch.qos.logback.classic.Level;
import com.dmatik.orefalerts.entity.CurrentAlert;
import com.dmatik.orefalerts.entity.CurrentAlertResponse;
import com.dmatik.orefalerts.entity.HistoryItem;
import com.dmatik.orefalerts.entity.HistoryResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URISyntaxException;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class OrefAlertsServiceUnitTest {

    private RestClient.Builder createCurrentBuilder() {
        JacksonJsonHttpMessageConverter converter = new JacksonJsonHttpMessageConverter();
        converter.setSupportedMediaTypes(Collections.singletonList(MediaType.ALL));
        return RestClient.builder()
                .defaultStatusHandler(HttpStatusCode::isError, new ServiceErrorHandler())
                .configureMessageConverters(converters -> converters
                        .disableDefaults()
                        .addCustomConverter(converter))
                .requestInterceptor(new CurrentAlertHttpRequestInterceptor());
    }

    private RestClient.Builder createHistoryBuilder() {
        return RestClient.builder()
                .defaultStatusHandler(HttpStatusCode::isError, new ServiceErrorHandler())
                .requestInterceptor(new HistoryHttpRequestInterceptor());
    }

    @ParameterizedTest
    @ValueSource(strings = {"TRUE", "true"})
    void getCurrentAlert_testModeWithLocation_returnsTestAlert(String flag) throws URISyntaxException {
        Map<String, String> env = Map.of(
                "CURRENT_ALERT_TEST_MODE", flag,
                "CURRENT_ALERT_TEST_MODE_LOC", "אשדוד"
        );
        OrefAlertsService service = new OrefAlertsService(createCurrentBuilder(), createHistoryBuilder(), env::get);

        CurrentAlertResponse response = service.getCurrentAlert();

        assertTrue(response.alert());
        assertEquals("133043790410000000", response.current().id());
        assertEquals("1", response.current().cat());
        assertEquals("ירי רקטות וטילים", response.current().title());
        assertEquals(List.of("אשדוד"), response.current().data());
    }

    @Test
    void getCurrentAlert_testModeWithoutLocation_defaultsLocationToEmptyString() throws URISyntaxException {
        Map<String, String> env = Map.of("CURRENT_ALERT_TEST_MODE", "TRUE");
        OrefAlertsService service = new OrefAlertsService(createCurrentBuilder(), createHistoryBuilder(), env::get);

        CurrentAlertResponse response = service.getCurrentAlert();

        assertTrue(response.alert());
        assertEquals(List.of(""), response.current().data());
    }

    @ParameterizedTest
    @ValueSource(strings = {"TRUE", "true"})
    void getCurrentAlert_mockModeTrue_callsPositiveMockUrl(String flag) throws URISyntaxException {
        RestClient.Builder builder = createCurrentBuilder();
        MockRestServiceServer server = MockRestServiceServer.createServer(builder);
        Map<String, String> env = Map.of("CURRENT_ALERT_MOCK", flag);
        OrefAlertsService service = new OrefAlertsService(builder, createHistoryBuilder(), env::get);

        server.expect(ExpectedCount.once(), requestTo(OrefAlertsService.URL_CURRENT_ALERT_MOCK))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(OrefAlertsService.HEADER_USER_AGENT_KEY, OrefAlertsService.HEADER_USER_AGENT_VALUE))
                .andExpect(header(OrefAlertsService.HEADER_REFERER_KEY, OrefAlertsService.HEADER_REFERER_VALUE))
                .andExpect(header(OrefAlertsService.HEADER_X_REQUESTED_WITH_KEY, OrefAlertsService.HEADER_X_REQUESTED_WITH_VALUE))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"id\":\"1\",\"cat\":\"1\",\"title\":\"t\",\"data\":[\"loc\"],\"desc\":\"d\"}"));

        CurrentAlertResponse response = service.getCurrentAlert();

        server.verify();
        assertTrue(response.alert());
        assertEquals("1", response.current().id());
    }

    @ParameterizedTest
    @ValueSource(strings = {"WRONG", "wrong"})
    void getCurrentAlert_mockModeWrong_callsWrongMockUrlAndReturnsFalse(String flag) throws URISyntaxException {
        RestClient.Builder builder = createCurrentBuilder();
        MockRestServiceServer server = MockRestServiceServer.createServer(builder);
        Map<String, String> env = Map.of("CURRENT_ALERT_MOCK", flag);
        OrefAlertsService service = new OrefAlertsService(builder, createHistoryBuilder(), env::get);

        server.expect(ExpectedCount.once(), requestTo(OrefAlertsService.URL_CURRENT_ALERT_MOCK_WRONG))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"unexpected\":\"field\"}"));

        CurrentAlertResponse response = service.getCurrentAlert();

        server.verify();
        assertFalse(response.alert());
        assertEquals(new CurrentAlert("", "", "", null, ""), response.current());
    }

    @ParameterizedTest
    @ValueSource(strings = {"BAD", "bad"})
    void getCurrentAlert_mockModeBad_callsBadMockUrlAndReturnsFalse(String flag) throws URISyntaxException {
        RestClient.Builder builder = createCurrentBuilder();
        MockRestServiceServer server = MockRestServiceServer.createServer(builder);
        Map<String, String> env = Map.of("CURRENT_ALERT_MOCK", flag);
        OrefAlertsService service = new OrefAlertsService(builder, createHistoryBuilder(), env::get);

        server.expect(ExpectedCount.once(), requestTo(OrefAlertsService.URL_CURRENT_ALERT_MOCK_BAD_JSON))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{bad json"));

        CurrentAlertResponse response = service.getCurrentAlert();

        server.verify();
        assertFalse(response.alert());
    }

    @Test
    void getCurrentAlert_restClientException_returnsEmptyAlertResponse() throws URISyntaxException {
        RestClient.Builder builder = mock(RestClient.Builder.class);
        when(builder.build()).thenThrow(new RestClientException("Connection refused"));
        OrefAlertsService service = new OrefAlertsService(builder, createHistoryBuilder(), k -> null);

        CurrentAlertResponse response = service.getCurrentAlert();

        assertFalse(response.alert());
        assertEquals(new CurrentAlert("", "", "", null, ""), response.current());
    }

    @Test
    void getCurrentAlert_unexpectedException_returnsEmptyAlertResponse() throws URISyntaxException {
        RestClient.Builder builder = mock(RestClient.Builder.class);
        when(builder.build()).thenThrow(new IllegalStateException("Unexpected failure"));
        OrefAlertsService service = new OrefAlertsService(builder, createHistoryBuilder(), k -> null);

        CurrentAlertResponse response = service.getCurrentAlert();

        assertFalse(response.alert());
    }

    @ParameterizedTest
    @ValueSource(strings = {"TRUE", "true"})
    void getHistory_testMode_returnsHardcodedTestHistory(String flag) throws URISyntaxException {
        Map<String, String> env = Map.of("HISTORY_TEST_MODE", flag);
        OrefAlertsService service = new OrefAlertsService(createCurrentBuilder(), createHistoryBuilder(), env::get);

        HistoryResponse response = service.getHistory();

        assertEquals(3, response.history().size());
        assertEquals(new HistoryItem("2024-07-03 17:26:48", "ירי רקטות וטילים", "תל אביב", 1), response.history().get(0));
    }

    @ParameterizedTest
    @ValueSource(strings = {"TRUE", "true"})
    void getHistory_mockModeTrue_callsHistoryMockUrl(String flag) throws URISyntaxException {
        RestClient.Builder historyBuilder = createHistoryBuilder();
        MockRestServiceServer server = MockRestServiceServer.createServer(historyBuilder);
        Map<String, String> env = Map.of("HISTORY_MOCK", flag);
        OrefAlertsService service = new OrefAlertsService(createCurrentBuilder(), historyBuilder, env::get);

        server.expect(ExpectedCount.once(), requestTo(OrefAlertsService.URL_HISTORY_MOCK))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("[{\"alertDate\":\"2024-07-03\",\"title\":\"t\",\"data\":\"loc\",\"category\":1}]"));

        HistoryResponse response = service.getHistory();

        server.verify();
        assertEquals(1, response.history().size());
    }

    @Test
    void getHistory_restClientException_returnsEmptyHistory() throws URISyntaxException {
        RestClient.Builder historyBuilder = mock(RestClient.Builder.class);
        when(historyBuilder.build()).thenThrow(new RestClientException("Timeout"));
        OrefAlertsService service = new OrefAlertsService(createCurrentBuilder(), historyBuilder, k -> null);

        HistoryResponse response = service.getHistory();

        assertTrue(response.history().isEmpty());
    }

    @Test
    void getHistory_unexpectedException_returnsEmptyHistory() throws URISyntaxException {
        RestClient.Builder historyBuilder = mock(RestClient.Builder.class);
        when(historyBuilder.build()).thenThrow(new IllegalStateException("Unexpected"));
        OrefAlertsService service = new OrefAlertsService(createCurrentBuilder(), historyBuilder, k -> null);

        HistoryResponse response = service.getHistory();

        assertTrue(response.history().isEmpty());
    }

    private OrefAlertsService serviceAnswering(String currentBody, String historyBody) {
        RestClient.Builder currentBuilder = createCurrentBuilder();
        RestClient.Builder historyBuilder = createHistoryBuilder();
        if (null != currentBody) {
            MockRestServiceServer.createServer(currentBuilder)
                    .expect(requestTo("https://www.oref.org.il/warningMessages/alert/Alerts.json"))
                    .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(currentBody));
        }
        if (null != historyBody) {
            MockRestServiceServer.createServer(historyBuilder)
                    .expect(requestTo("https://www.oref.org.il/warningMessages/alert/History/AlertsHistory.json"))
                    .andRespond(withStatus(HttpStatus.OK).contentType(MediaType.APPLICATION_JSON).body(historyBody));
        }
        Map<String, String> env = Map.of();
        return new OrefAlertsService(currentBuilder, historyBuilder, env::get);
    }

    @Test
    void getCurrentAlert_activeAlert_logsResponseAtInfo() throws URISyntaxException {
        OrefAlertsService service = serviceAnswering(
                "{\"id\":\"1\",\"cat\":\"1\",\"title\":\"t\",\"data\":[\"אשדוד\"],\"desc\":\"d\"}", null);

        try (LogCapture logs = new LogCapture(OrefAlertsService.class)) {
            CurrentAlertResponse response = service.getCurrentAlert();

            assertTrue(response.alert());
            assertEquals(List.of(response.toString()), logs.messages(Level.INFO));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{\"unexpected\":\"shape\"}"})
    void getCurrentAlert_noAlert_logsResponseAtDebugOnly(String body) throws URISyntaxException {
        OrefAlertsService service = serviceAnswering(body, null);

        try (LogCapture logs = new LogCapture(OrefAlertsService.class)) {
            CurrentAlertResponse response = service.getCurrentAlert();

            assertFalse(response.alert());
            assertEquals(List.of(), logs.messages(Level.INFO));
            assertTrue(logs.messages(Level.DEBUG).contains(response.toString()));
        }
    }

    @Test
    void getHistory_withItems_logsResponseAtInfo() throws URISyntaxException {
        OrefAlertsService service = serviceAnswering(null,
                "[{\"alertDate\":\"2024-07-03 17:26:48\",\"title\":\"t\",\"data\":\"אשדוד\",\"category\":1}]");

        try (LogCapture logs = new LogCapture(OrefAlertsService.class)) {
            HistoryResponse response = service.getHistory();

            assertEquals(1, response.history().size());
            assertEquals(List.of(response.toString()), logs.messages(Level.INFO));
        }
    }

    @Test
    void getHistory_empty_logsResponseAtDebugOnly() throws URISyntaxException {
        OrefAlertsService service = serviceAnswering(null, "[]");

        try (LogCapture logs = new LogCapture(OrefAlertsService.class)) {
            HistoryResponse response = service.getHistory();

            assertEquals(List.of(), logs.messages(Level.INFO));
            assertEquals(List.of(response.toString()), logs.messages(Level.DEBUG));
        }
    }
}
