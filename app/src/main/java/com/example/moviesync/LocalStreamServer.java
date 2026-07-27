package com.example.moviesync;

import org.java_websocket.server.WebSocketServer;
import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;

public class LocalStreamServer extends WebSocketServer {

    public LocalStreamServer(int port) {
        super(new InetSocketAddress(port));
        setReuseAddr(true);
        setConnectionLostTimeout(0);
    }

    @Override
    public void onOpen(WebSocket conn, ClientHandshake handshake) {
        System.out.println("New receiver connected: " + conn.getRemoteSocketAddress());
    }

    @Override
    public void onClose(WebSocket conn, int code, String reason, boolean remote) {}

    @Override
    public void onMessage(WebSocket conn, String message) {}

    @Override
    public void onError(WebSocket conn, Exception ex) { ex.printStackTrace(); }

    @Override
    public void onStart() {
        System.out.println("WebSocket Streaming Server online on port: " + getPort());
    }

    public void broadcastChunk(byte[] chunk, int bytesRead) {
        ByteBuffer buffer = ByteBuffer.wrap(chunk, 0, bytesRead);
        broadcast(buffer);
    }
}