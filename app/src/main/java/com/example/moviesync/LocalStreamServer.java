package com.example.moviesync;

import android.content.Context;
import android.content.Intent;

import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;
import org.json.JSONObject;

import java.net.InetSocketAddress;

public class LocalStreamServer extends WebSocketServer {

    private final Context context;

    public LocalStreamServer(Context context, int port) {
        super(new InetSocketAddress(port));
        this.context = context;
    }

    @Override
    public void onOpen(WebSocket conn, ClientHandshake handshake) {
        System.out.println("New browser connected for WebRTC: " + conn.getRemoteSocketAddress());

        // Trigger the WebRTC handshake when a browser connects
        Intent intent = new Intent(context, AudioCaptureService.class);
        intent.setAction("START_OFFER");
        context.startService(intent);
    }

    @Override
    public void onClose(WebSocket conn, int code, String reason, boolean remote) {
        System.out.println("Browser disconnected");
    }

    @Override
    public void onMessage(WebSocket conn, String message) {
        try {
            JSONObject json = new JSONObject(message);
            Intent intent = new Intent(context, AudioCaptureService.class);

            if (json.has("answer")) {
                intent.setAction("PROCESS_ANSWER");
                intent.putExtra("SDP_ANSWER", json.getJSONObject("answer").getString("sdp"));
                context.startService(intent);
            } else if (json.has("candidate")) {
                intent.setAction("PROCESS_ICE");
                JSONObject candidate = json.getJSONObject("candidate");
                intent.putExtra("ICE_SDP", candidate.getString("candidate"));
                intent.putExtra("ICE_SDP_MID", candidate.getString("sdpMid"));
                intent.putExtra("ICE_SDP_MLINE_INDEX", candidate.getInt("sdpMLineIndex"));
                context.startService(intent);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onError(WebSocket conn, Exception ex) {
        ex.printStackTrace();
    }

    @Override
    public void onStart() {
        System.out.println("WebRTC Signaling Server online on port: " + getPort());
    }
}