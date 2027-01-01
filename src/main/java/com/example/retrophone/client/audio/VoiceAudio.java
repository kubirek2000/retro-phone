package com.example.retrophone.client.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.TargetDataLine;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** Microphone and speaker for one call, using the default system devices (16 kHz mono, 20 ms packets). */
public final class VoiceAudio {
    private static final AudioFormat FORMAT = new AudioFormat(16000f, 16, 1, true, false);
    private static final int SAMPLES = 320;

    private final ArrayBlockingQueue<byte[]> incoming = new ArrayBlockingQueue<>(10);
    private volatile boolean running = true;
    private volatile boolean muted;
    private volatile float volume = 1f;

    /** @param send receives encoded packets; @param problem receives a message if a device fails. */
    public VoiceAudio(Consumer<byte[]> send, Consumer<String> problem) {
        start("retrophone-mic", () -> capture(send, problem));
        start("retrophone-speaker", () -> playback(problem));
    }

    private static void start(String name, Runnable task) {
        Thread thread = new Thread(task, name);
        thread.setDaemon(true);
        thread.start();
    }

    public void play(byte[] packet) {
        if (!incoming.offer(packet)) { // running behind: drop the oldest to keep latency low
            incoming.poll();
            incoming.offer(packet);
        }
    }

    public boolean isMuted() { return muted; }
    public void toggleMute() { muted = !muted; }
    public void setVolume(float value) { volume = value; }
    public void stop() { running = false; }

    private void capture(Consumer<byte[]> send, Consumer<String> problem) {
        try (TargetDataLine line = AudioSystem.getTargetDataLine(FORMAT)) {
            line.open(FORMAT, SAMPLES * 2 * 4);
            line.start();
            Adpcm encoder = new Adpcm();
            byte[] bytes = new byte[SAMPLES * 2];
            short[] pcm = new short[SAMPLES];
            while (running) {
                if (line.read(bytes, 0, bytes.length) < bytes.length || muted) continue;
                for (int i = 0; i < SAMPLES; i++) {
                    pcm[i] = (short) ((bytes[i * 2] & 0xFF) | (bytes[i * 2 + 1] << 8));
                }
                send.accept(encoder.encode(pcm));
            }
        } catch (Exception e) {
            if (running) problem.accept("Microphone unavailable");
        }
    }

    private void playback(Consumer<String> problem) {
        try (SourceDataLine line = AudioSystem.getSourceDataLine(FORMAT)) {
            line.open(FORMAT, SAMPLES * 2 * 6);
            line.start();
            while (running) {
                byte[] packet = incoming.poll(100, TimeUnit.MILLISECONDS);
                if (packet == null) continue;
                short[] pcm = Adpcm.decode(packet);
                byte[] bytes = new byte[pcm.length * 2];
                for (int i = 0; i < pcm.length; i++) {
                    int sample = (int) (pcm[i] * volume);
                    bytes[i * 2] = (byte) sample;
                    bytes[i * 2 + 1] = (byte) (sample >> 8);
                }
                line.write(bytes, 0, bytes.length);
            }
        } catch (Exception e) {
            if (running) problem.accept("Speaker unavailable");
        }
    }
}
