package com.example.moviesync;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import org.json.JSONObject;
import org.webrtc.AudioTrack;
import org.webrtc.IceCandidate;
import org.webrtc.SessionDescription;

public class AudioCaptureService extends Service implements WebRTCManager.Listener {

    private static final String CHANNEL_ID = "AudioCaptureChannel";
    private static final int NOTIFICATION_ID = 101;

    private WebRTCManager webRTCManager;

    private int resultCode;
    private Intent projectionData;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("MovieSync Active")
                .setContentText("Transmitting audio via WebRTC...")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();

        startForeground(NOTIFICATION_ID, notification);
        initializeWebRTC();
    }

    private void initializeWebRTC() {
        webRTCManager = new WebRTCManager(this, this);
        webRTCManager.initPeerConnection();
        // WebRTC defaults to microphone. Injecting the system audio via MediaProjection
        // requires a custom AudioDeviceModule, which is the next major bridge to build.
        webRTCManager.createAudioTrack("MOVIE_SYNC_AUDIO");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            if (intent.hasExtra("RESULT_CODE")) {
                resultCode = intent.getIntExtra("RESULT_CODE", 0);
                projectionData = intent.getParcelableExtra("DATA_INTENT");
            }

            if (intent.getAction() != null) {
                switch (intent.getAction()) {
                    case "START_OFFER":
                        webRTCManager.createOffer();
                        break;
                    case "PROCESS_ANSWER":
                        String sdpAnswer = intent.getStringExtra("SDP_ANSWER");
                        webRTCManager.setRemoteDescription(new SessionDescription(SessionDescription.Type.ANSWER, sdpAnswer));
                        break;
                    case "PROCESS_ICE":
                        String iceSdp = intent.getStringExtra("ICE_SDP");
                        String iceSdpMid = intent.getStringExtra("ICE_SDP_MID");
                        int iceSdpMLineIndex = intent.getIntExtra("ICE_SDP_MLINE_INDEX", 0);
                        webRTCManager.addIceCandidate(new IceCandidate(iceSdpMid, iceSdpMLineIndex, iceSdp));
                        break;
                }
            }
        }
        return START_STICKY;
    }

    @Override
    public void onIceCandidateGenerated(IceCandidate candidate) {
        try {
            JSONObject json = new JSONObject();
            JSONObject cand = new JSONObject();
            cand.put("candidate", candidate.sdp);
            cand.put("sdpMid", candidate.sdpMid);
            cand.put("sdpMLineIndex", candidate.sdpMLineIndex);
            json.put("candidate", cand);

            if (MainActivity.streamServer != null) {
                MainActivity.streamServer.broadcast(json.toString());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onLocalDescriptionCreated(SessionDescription sdp) {
        try {
            JSONObject json = new JSONObject();
            JSONObject desc = new JSONObject();
            desc.put("type", sdp.type.canonicalForm());
            desc.put("sdp", sdp.description);
            // The JSON format expected by the browser: { "offer": { "type": "offer", "sdp": "..." } }
            json.put(sdp.type.canonicalForm(), desc);

            if (MainActivity.streamServer != null) {
                MainActivity.streamServer.broadcast(json.toString());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onRemoteAudioStreamTrackReceived(AudioTrack track) {
        // The host device doesn't need to play back received audio, so we do nothing here.
        track.setEnabled(true);
    }

    @Override
    public void onDestroy() {
        if (webRTCManager != null) {
            webRTCManager.close();
        }
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "MovieSync Audio Capture Service",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
}