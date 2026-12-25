package com.dmatik.orefalerts.e2e;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Local server that accepts connections and then stalls, keeping them open until it is closed.
 */
final class StalledServer implements AutoCloseable {

    enum Stall {
        BEFORE_RESPONSE,
        MID_BODY
    }

    private static final byte[] PARTIAL_RESPONSE = ("HTTP/1.1 200 OK\r\n"
            + "Content-Type: application/json\r\n"
            + "Content-Length: 1000\r\n"
            + "\r\n"
            + "[{\"id\":\"1\"").getBytes(StandardCharsets.UTF_8);

    private final ServerSocket serverSocket;
    private final Queue<Socket> connections = new ConcurrentLinkedQueue<>();
    private volatile Stall stall = Stall.BEFORE_RESPONSE;

    StalledServer() throws IOException {
        this.serverSocket = new ServerSocket(0, 0, InetAddress.getByName("127.0.0.1"));
        Thread.ofVirtual().start(this::acceptConnections);
    }

    private void acceptConnections() {
        while (!serverSocket.isClosed()) {
            try {
                Socket connection = serverSocket.accept();
                connections.add(connection);
                if (stall == Stall.MID_BODY) {
                    connection.getOutputStream().write(PARTIAL_RESPONSE);
                    connection.getOutputStream().flush();
                }
            } catch (IOException e) {
                // The server was closed, or the client gave up on this connection.
            }
        }
    }

    void stallAt(Stall stall) {
        this.stall = stall;
    }

    String url() {
        return "http://127.0.0.1:" + serverSocket.getLocalPort() + "/";
    }

    @Override
    public void close() throws IOException {
        serverSocket.close();
        for (Socket connection : connections) {
            connection.close();
        }
    }
}
