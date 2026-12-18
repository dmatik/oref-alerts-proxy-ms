package com.dmatik.orefalerts.e2e;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Lightweight local HTTP stub server simulating Pikud Ha-Oref endpoints for in-process E2E tests.
 */
final class OrefStubServer implements AutoCloseable {

    record StubResponse(int statusCode, String contentType, byte[] body) {
    }

    private final HttpServer server;
    private final AtomicReference<StubResponse> currentResponse =
            new AtomicReference<>(new StubResponse(200, "application/json", new byte[0]));
    private final AtomicReference<StubResponse> historyResponse =
            new AtomicReference<>(new StubResponse(200, "application/json", new byte[0]));
    private final AtomicReference<Headers> lastCurrentHeaders = new AtomicReference<>();
    private final AtomicReference<Headers> lastHistoryHeaders = new AtomicReference<>();

    OrefStubServer() throws IOException {
        this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        this.server.createContext("/current", exchange -> {
            Headers copied = new Headers();
            copied.putAll(exchange.getRequestHeaders());
            lastCurrentHeaders.set(copied);
            writeResponse(exchange, currentResponse.get());
        });
        this.server.createContext("/history", exchange -> {
            Headers copied = new Headers();
            copied.putAll(exchange.getRequestHeaders());
            lastHistoryHeaders.set(copied);
            writeResponse(exchange, historyResponse.get());
        });
        this.server.start();
    }

    private static void writeResponse(com.sun.net.httpserver.HttpExchange exchange, StubResponse stub) throws IOException {
        if (stub.contentType() != null) {
            exchange.getResponseHeaders().set("Content-Type", stub.contentType());
        }
        byte[] body = stub.body() != null ? stub.body() : new byte[0];
        if (body.length == 0) {
            exchange.sendResponseHeaders(stub.statusCode(), -1);
        } else {
            exchange.sendResponseHeaders(stub.statusCode(), body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        }
        exchange.close();
    }

    String currentUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/current";
    }

    String historyUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/history";
    }

    void stubCurrent(int statusCode, String contentType, String body) {
        currentResponse.set(new StubResponse(statusCode, contentType, body.getBytes(StandardCharsets.UTF_8)));
    }

    void stubHistory(int statusCode, String contentType, String body) {
        historyResponse.set(new StubResponse(statusCode, contentType, body.getBytes(StandardCharsets.UTF_8)));
    }

    Headers lastCurrentHeaders() {
        return lastCurrentHeaders.get();
    }

    Headers lastHistoryHeaders() {
        return lastHistoryHeaders.get();
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
