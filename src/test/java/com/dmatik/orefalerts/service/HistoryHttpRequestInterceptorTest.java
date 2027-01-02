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

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HistoryHttpRequestInterceptorTest {

    private final HistoryHttpRequestInterceptor interceptor = new HistoryHttpRequestInterceptor();

    private ClientHttpResponse executeWithBody(String rawBody, HttpStatus status) throws IOException {
        HttpRequest request = mock(HttpRequest.class);
        ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);
        MockClientHttpResponse upstream = new MockClientHttpResponse(
                rawBody.getBytes(StandardCharsets.UTF_8), status);
        upstream.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        when(execution.execute(request, new byte[0])).thenReturn(upstream);

        return interceptor.intercept(request, new byte[0], execution);
    }

    @Test
    void intercept_validJsonArray_returnsCleanedJsonAndPreservesMetadata() throws IOException {
        String validJson = "[{\"alertDate\":\"2024-07-03 17:26:52\",\"title\":\"ירי\",\"data\":\"בטחה\",\"category\":1}]";

        ClientHttpResponse result = executeWithBody(validJson, HttpStatus.OK);

        String body = new String(result.getBody().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(validJson, body);
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals("OK", result.getStatusText());
        assertEquals(MediaType.APPLICATION_JSON, result.getHeaders().getContentType());
        result.close();
    }

    @Test
    void intercept_dirtyResponseWithBomControlCharsAndLeadingJunk_extractsValidJsonArray() throws IOException {
        String dirty = "\uFEFF  prefix\r\n\t\u0000\u00a0[{\"alertDate\":\"2024-07-03\",\"title\":\"ירי\r\n\",\"data\":\"גילת\",\"category\":1}]";

        ClientHttpResponse result = executeWithBody(dirty, HttpStatus.OK);

        String body = new String(result.getBody().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals("[{\"alertDate\":\"2024-07-03\",\"title\":\"ירי\",\"data\":\"גילת\",\"category\":1}]", body);
    }

    @Test
    void intercept_malformedJsonContainingOpenBracket_returnsNullBody() throws IOException {
        ClientHttpResponse result = executeWithBody("[not valid json", HttpStatus.OK);

        assertNull(result.getBody());
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals("OK", result.getStatusText());
        assertEquals(MediaType.APPLICATION_JSON, result.getHeaders().getContentType());
        result.close();
    }

    @Test
    void intercept_emptyOrPlainTextResponseWithoutBracket_returnsNullBody() throws IOException {
        ClientHttpResponse result = executeWithBody("   \r\n\t  ", HttpStatus.OK);

        assertNull(result.getBody());
        assertEquals(HttpStatus.OK, result.getStatusCode());
    }

    @Test
    void intercept_closeDelegatesToUnderlyingResponse() throws IOException {
        HttpRequest request = mock(HttpRequest.class);
        ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);
        ClientHttpResponse upstream = mock(ClientHttpResponse.class);
        when(upstream.getBody()).thenReturn(new ByteArrayInputStream("[]".getBytes(StandardCharsets.UTF_8)));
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
    void intercept_validJsonArray_logsJsonAtDebugOnly() throws IOException {
        try (LogCapture logs = new LogCapture(HistoryHttpRequestInterceptor.class)) {
            executeWithBody("[{\"category\":1}]", HttpStatus.OK);

            assertEquals(List.of(), logs.messages(Level.INFO));
            assertEquals(List.of("History JSON: [{\"category\":1}]"), logs.messages(Level.DEBUG));
        }
    }
}
