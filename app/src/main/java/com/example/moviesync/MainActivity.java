package com.example.moviesync;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.media.projection.MediaProjectionManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    public static LocalStreamServer streamServer;
    private WebServer webServer;
    private TextView tvServerIp;
    private ImageView ivQrCode;

    private final ActivityResultLauncher<Intent> mediaProjectionLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent serviceIntent = new Intent(this, AudioCaptureService.class);
                    serviceIntent.putExtra("RESULT_CODE", result.getResultCode());
                    serviceIntent.putExtra("DATA_INTENT", result.getData());

                    // THE FIX 1: Use ContextCompat to prevent background crashes on API 24/25
                    ContextCompat.startForegroundService(this, serviceIntent);

                    tvServerIp.setText(tvServerIp.getText() + "\nStatus: BROADCASTING LIVE AUDIO");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // THE FIX 2: Request microphone permission so WebRTC doesn't silently fail
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, 100);
        }

        tvServerIp = findViewById(R.id.tvServerIp);
        ivQrCode = findViewById(R.id.ivQrCode);
        Button btnStartBroadcast = findViewById(R.id.btnSelectFile);
        btnStartBroadcast.setText("Start System Audio Broadcast");

        initServers();

        btnStartBroadcast.setOnClickListener(v -> {
            MediaProjectionManager projectionManager =
                    (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
            mediaProjectionLauncher.launch(projectionManager.createScreenCaptureIntent());
        });
    }

    private void initServers() {
        try {
            webServer = new WebServer(this, 8080);
            webServer.start();

            streamServer = new LocalStreamServer(this, 8887);
            new Thread(() -> streamServer.run()).start();

            String ip = getDeviceIpAddress();
            String partyUrl = "http://" + ip + ":8080";
            tvServerIp.setText("Scan QR to Listen: " + partyUrl);
            generateQrCode(partyUrl);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String getDeviceIpAddress() {
        try {
            List<NetworkInterface> interfaces = Collections.list(NetworkInterface.getNetworkInterfaces());
            for (NetworkInterface intf : interfaces) {
                if (!intf.isUp() || intf.isLoopback()) continue;
                for (InetAddress addr : Collections.list(intf.getInetAddresses())) {
                    if (!addr.isLoopbackAddress()) {
                        String sAddr = addr.getHostAddress();
                        if (sAddr != null && sAddr.indexOf(':') < 0) {
                            if (sAddr.startsWith("192.168.") || sAddr.startsWith("10.")) {
                                return sAddr;
                            }
                        }
                    }
                }
            }
            for (NetworkInterface intf : interfaces) {
                if (!intf.isUp() || intf.isLoopback()) continue;
                for (InetAddress addr : Collections.list(intf.getInetAddresses())) {
                    if (!addr.isLoopbackAddress() && addr.getHostAddress().indexOf(':') < 0) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return "IP_NOT_FOUND";
    }

    private void generateQrCode(String text) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix bitMatrix = writer.encode(text, BarcodeFormat.QR_CODE, 512, 512);
            Bitmap bmp = Bitmap.createBitmap(512, 512, Bitmap.Config.RGB_565);
            for (int x = 0; x < 512; x++) {
                for (int y = 0; y < 512; y++) {
                    bmp.setPixel(x, y, bitMatrix.get(x, y) ? Color.BLACK : Color.WHITE);
                }
            }
            ivQrCode.setImageBitmap(bmp);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (webServer != null) webServer.stop();
        if (streamServer != null) {
            try { streamServer.stop(); } catch (Exception ignored) {}
        }
    }
}