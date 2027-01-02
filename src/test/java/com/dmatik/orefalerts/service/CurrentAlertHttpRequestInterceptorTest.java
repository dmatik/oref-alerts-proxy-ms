package com.dmatik.orefalerts.service;

import ch.qos.logback.classic.Level;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.mock.http.client.MockClientHttpResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CurrentAlertHttpRequestInterceptorTest {

    private static final String EXPECTED_EMPTY_JSON =
            "{\"id\": \"\",\"cat\": \"\",\"title\": \"EMPTY_RESPONSE\",\"data\": null,\"desc\": \"\"}";

    private final CurrentAlertHttpRequestInterceptor interceptor = new CurrentAlertHttpRequestInterceptor();

    private ClientHttpResponse executeWithBody(String rawBody, HttpStatus status) throws IOException {
        HttpRequest request = mock(HttpRequest.class);
        ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);
        MockClientHttpResponse upstream = new MockClientHttpResponse(
                rawBody.getBytes(StandardCharsets.UTF_8), status);
        upstream.getHeaders().setContentType(MediaType.TEXT_PLAIN);
        when(execution.execute(request, new byte[0])).thenReturn(upstream);

        return interceptor.intercept(request, new byte[0], execution);
    }

    @Test
    void intercept_validJson_returnsCleanedJsonAndPreservesMetadata() throws IOException {
        String validJson = "{\"id\":\"123\",\"cat\":\"1\",\"title\":\"alert\",\"data\":[\"אשדוד\"],\"desc\":\"desc\"}";

        ClientHttpResponse result = executeWithBody(validJson, HttpStatus.OK);

        String body = new String(result.getBody().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(validJson, body);
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals("OK", result.getStatusText());
        assertEquals(MediaType.TEXT_PLAIN, result.getHeaders().getContentType());
        result.close();
    }

    @Test
    void intercept_dirtyResponseWithBomControlCharsAndLeadingJunk_extractsValidJson() throws IOException {
        String dirty = "\uFEFF  junk\r\n\t\u0000\u0001\u00a0{\"id\":\"123\",\"title\":\"ירי\r\n\tטילים\",\"data\":[\"סעד\"]}";

        ClientHttpResponse result = executeWithBody(dirty, HttpStatus.OK);

        String body = new String(result.getBody().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals("{\"id\":\"123\",\"title\":\"יריטילים\",\"data\":[\"סעד\"]}", body);
    }

    @Test
    void intercept_malformedJsonContainingOpenBrace_returnsEmptyResponseJson() throws IOException {
        ClientHttpResponse result = executeWithBody("{not valid json", HttpStatus.OK);

        String body = new String(result.getBody().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(EXPECTED_EMPTY_JSON, body);
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals("OK", result.getStatusText());
        assertEquals(MediaType.TEXT_PLAIN, result.getHeaders().getContentType());
        result.close();
    }

    @Test
    void intercept_emptyOrPlainTextResponseWithoutBrace_returnsEmptyResponseJson() throws IOException {
        ClientHttpResponse result = executeWithBody("   \r\n\t\uFEFF  ", HttpStatus.OK);

        String body = new String(result.getBody().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(EXPECTED_EMPTY_JSON, body);
        assertEquals(HttpStatus.OK, result.getStatusCode());
    }

    @Test
    void intercept_closeDelegatesToUnderlyingResponse() throws IOException {
        HttpRequest request = mock(HttpRequest.class);
        ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);
        ClientHttpResponse upstream = mock(ClientHttpResponse.class);
        when(upstream.getBody()).thenReturn(new java.io.ByteArrayInputStream("{\"id\":\"1\"}".getBytes(StandardCharsets.UTF_8)));
        when(upstream.getStatusCode()).thenReturn(HttpStatus.OK);
        when(upstream.getStatusText()).thenReturn("OK");
        when(upstream.getHeaders()).thenReturn(new HttpHeaders());
        when(execution.execute(request, new byte[0])).thenReturn(upstream);

        ClientHttpResponse result = interceptor.intercept(request, new byte[0], execution);
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals("OK", result.getStatusText());
        assertTrue(result.getHeaders().isEmpty());
        result.close();

        verify(upstream).close();
    }

    @Test
    void intercept_validJson_logsJsonAtDebugOnly() throws IOException {
        try (LogCapture logs = new LogCapture(CurrentAlertHttpRequestInterceptor.class)) {
            executeWithBody("{\"id\":\"123\"}", HttpStatus.OK);

            assertEquals(List.of(), logs.messages(Level.INFO));
            assertEquals(List.of("Current Alert JSON: {\"id\":\"123\"}"), logs.messages(Level.DEBUG));
        }
    }
}
