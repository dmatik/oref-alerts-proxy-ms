package com.dmatik.orefalerts.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.client.MockClientHttpResponse;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.mock;

class ServiceErrorHandlerTest {

    private final ServiceErrorHandler handler = new ServiceErrorHandler();
    private final HttpRequest request = mock(HttpRequest.class);

    @Test
    void handle_5xxServerError_logsWithoutThrowing() {
        MockClientHttpResponse response = new MockClientHttpResponse(
                "Internal Error".getBytes(StandardCharsets.UTF_8),
                HttpStatus.INTERNAL_SERVER_ERROR);

        assertDoesNotThrow(() -> handler.handle(request, response));
    }

    @Test
    void handle_404NotFound_logsWithoutThrowing() {
        MockClientHttpResponse response = new MockClientHttpResponse(
                "Not Found".getBytes(StandardCharsets.UTF_8),
                HttpStatus.NOT_FOUND);

        assertDoesNotThrow(() -> handler.handle(request, response));
    }

    @Test
    void handle_400BadRequest_logsWithoutThrowing() {
        MockClientHttpResponse response = new MockClientHttpResponse(
                "Bad Request".getBytes(StandardCharsets.UTF_8),
                HttpStatus.BAD_REQUEST);

        assertDoesNotThrow(() -> handler.handle(request, response));
    }

    @Test
    void handle_403Forbidden_logsWithoutThrowing() {
        MockClientHttpResponse response = new MockClientHttpResponse(
                "Forbidden".getBytes(StandardCharsets.UTF_8),
                HttpStatus.FORBIDDEN);

        assertDoesNotThrow(() -> handler.handle(request, response));
    }
}
