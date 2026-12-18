package com.dmatik.orefalerts.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.RestClient;

import java.io.IOException;

public class ServiceErrorHandler implements RestClient.ResponseSpec.ErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(ServiceErrorHandler.class);

    @Override
    public void handle(HttpRequest request, ClientHttpResponse response) throws IOException {
        HttpStatusCode statusCode = response.getStatusCode();

        if (statusCode.is5xxServerError()) {
            // handle 5xx errors
            // raw http status code e.g `500`
            log.error("Server error");
            log.error(String.valueOf(statusCode.value()));

            // http status code e.g. `500 INTERNAL_SERVER_ERROR`
            log.error(String.valueOf(statusCode));

        } else if (statusCode.is4xxClientError()) {
            // handle 4xx errors
            // raw http status code e.g `404`
            log.error("Client error");
            log.error(String.valueOf(statusCode.value()));

            // http status code e.g. `404 NOT_FOUND`
            log.error(String.valueOf(statusCode));

            // get response body
            log.error(String.valueOf(response.getBody()));

            if (statusCode.isSameCodeAs(HttpStatus.NOT_FOUND)) {
                log.error("HTTP not found");
            }
        }
    }
}
