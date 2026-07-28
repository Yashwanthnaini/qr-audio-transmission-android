package com.example.moviesync;

import android.content.Context;

import org.webrtc.AudioSource;
import org.webrtc.AudioTrack;
import org.webrtc.DataChannel;
import org.webrtc.IceCandidate;
import org.webrtc.MediaConstraints;
import org.webrtc.MediaStream;
import org.webrtc.PeerConnection;
import org.webrtc.PeerConnectionFactory;
import org.webrtc.RtpReceiver;
import org.webrtc.SdpObserver;
import org.webrtc.SessionDescription;
import org.webrtc.audio.JavaAudioDeviceModule;

import java.util.Collections;
import java.util.List;

public class WebRTCManager {

    public interface Listener {
        void onIceCandidateGenerated(IceCandidate candidate);
        void onLocalDescriptionCreated(SessionDescription sdp);
        void onRemoteAudioStreamTrackReceived(AudioTrack track);
    }

    private final Context context;
    private final Listener listener;

    private PeerConnectionFactory factory;
    private PeerConnection peerConnection;
    private AudioTrack localAudioTrack;
    private AudioSource localAudioSource;

    public WebRTCManager(Context context, Listener listener) {
        this.context = context;
        this.listener = listener;
        initializeFactory();
    }

    private void initializeFactory() {
        PeerConnectionFactory.InitializationOptions initializationOptions =
                PeerConnectionFactory.InitializationOptions.builder(context)
                        .setEnableInternalTracer(true)
                        .createInitializationOptions();
        PeerConnectionFactory.initialize(initializationOptions);

        // Turn off DSP filters so media audio retains high fidelity
        JavaAudioDeviceModule adm = JavaAudioDeviceModule.builder(context)
                .setUseHardwareAcousticEchoCanceler(false)
                .setUseHardwareNoiseSuppressor(false)
                .createAudioDeviceModule();

        PeerConnectionFactory.Options options = new PeerConnectionFactory.Options();
        factory = PeerConnectionFactory.builder()
                .setOptions(options)
                .setAudioDeviceModule(adm)
                .createPeerConnectionFactory();
    }

    public void initPeerConnection() {
        List<PeerConnection.IceServer> iceServers = Collections.emptyList();

        PeerConnection.RTCConfiguration rtcConfig = new PeerConnection.RTCConfiguration(iceServers);
        rtcConfig.sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN;

        peerConnection = factory.createPeerConnection(rtcConfig, new PeerConnection.Observer() {
            @Override public void onSignalingChange(PeerConnection.SignalingState state) {}
            @Override public void onIceConnectionChange(PeerConnection.IceConnectionState state) {}
            @Override public void onIceConnectionReceivingChange(boolean receiving) {}
            @Override public void onIceGatheringChange(PeerConnection.IceGatheringState state) {}

            @Override
            public void onIceCandidate(IceCandidate candidate) {
                if (candidate != null) {
                    listener.onIceCandidateGenerated(candidate);
                }
            }

            @Override public void onIceCandidatesRemoved(IceCandidate[] candidates) {}

            @Override
            public void onAddStream(MediaStream stream) {
                if (stream != null && !stream.audioTracks.isEmpty()) {
                    listener.onRemoteAudioStreamTrackReceived(stream.audioTracks.get(0));
                }
            }

            @Override public void onRemoveStream(MediaStream stream) {}
            @Override public void onDataChannel(DataChannel channel) {}
            @Override public void onRenegotiationNeeded() {}

            @Override
            public void onAddTrack(RtpReceiver receiver, MediaStream[] streams) {
                if (receiver != null && receiver.track() instanceof AudioTrack) {
                    listener.onRemoteAudioStreamTrackReceived((AudioTrack) receiver.track());
                }
            }
        });
    }

    public AudioTrack createAudioTrack(String trackId) {
        MediaConstraints constraints = new MediaConstraints();
        localAudioSource = factory.createAudioSource(constraints);
        localAudioTrack = factory.createAudioTrack(trackId, localAudioSource);

        if (peerConnection != null) {
            peerConnection.addTrack(localAudioTrack, Collections.singletonList("MOVIE_SYNC_MEDIA_STREAM"));
        }
        return localAudioTrack;
    }

    public void createOffer() {
        MediaConstraints constraints = new MediaConstraints();
        constraints.mandatory.add(new MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"));
        constraints.mandatory.add(new MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"));

        if (peerConnection != null) {
            peerConnection.createOffer(new SimpleSdpObserver() {
                @Override
                public void onCreateSuccess(SessionDescription desc) {
                    if (desc != null) {
                        peerConnection.setLocalDescription(new SimpleSdpObserver(), desc);
                        listener.onLocalDescriptionCreated(desc);
                    }
                }
            }, constraints);
        }
    }

    public void setRemoteDescription(SessionDescription sdp) {
        if (peerConnection != null) {
            peerConnection.setRemoteDescription(new SimpleSdpObserver(), sdp);
        }
    }

    public void addIceCandidate(IceCandidate candidate) {
        if (peerConnection != null) {
            peerConnection.addIceCandidate(candidate);
        }
    }

    public void close() {
        if (localAudioTrack != null) localAudioTrack.dispose();
        if (localAudioSource != null) localAudioSource.dispose();
        if (peerConnection != null) peerConnection.close();
        if (factory != null) factory.dispose();
    }

    public static class SimpleSdpObserver implements SdpObserver {
        @Override public void onCreateSuccess(SessionDescription desc) {}
        @Override public void onSetSuccess() {}
        @Override public void onCreateFailure(String reason) {}
        @Override public void onSetFailure(String reason) {}
    }
}