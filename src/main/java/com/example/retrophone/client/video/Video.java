package com.example.retrophone.client.video;

import com.example.retrophone.RetroPhone;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.util.function.Consumer;

/**
 * Video of a call. The camera is the game picture itself: BACK shows what you see,
 * FRONT switches to the third person front view so that you are in the picture.
 */
public final class Video {
    public enum Camera { OFF, FRONT, BACK }

    private static final int EVERY_TICKS = 3; // about 7 frames per second

    public static final Screen LOCAL = new Screen("video/local");
    public static final Screen REMOTE = new Screen("video/remote");

    private static Camera camera = Camera.OFF;
    private static Perspective previous;
    private static Consumer<byte[]> sink;
    private static int ticks;
    private static boolean busy;
    /** Changes whenever the camera changes, so late frames are thrown away. */
    private static int session;

    public static Camera camera() { return camera; }

    public static void start(Consumer<byte[]> send) {
        stop();
        sink = send;
    }

    public static void stop() {
        setCamera(Camera.OFF);
        sink = null;
        REMOTE.clear();
    }

    public static void setCamera(Camera next) {
        if (next == camera) return;
        MinecraftClient game = MinecraftClient.getInstance();
        if (next == Camera.FRONT) {
            previous = game.options.getPerspective();
            game.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
        } else if (camera == Camera.FRONT && previous != null) {
            game.options.setPerspective(previous);
        }
        if (next == Camera.BACK && camera == Camera.OFF) game.options.setPerspective(Perspective.FIRST_PERSON);
        camera = next;
        session++;
        LOCAL.clear();
    }

    public static void tick(MinecraftClient game) {
        if (camera == Camera.OFF || sink == null || busy || ++ticks < EVERY_TICKS) return;
        // Never send menus, chat or inventories.
        if (game.currentScreen != null || game.world == null) return;
        ticks = 0;
        busy = true;
        int current = session;
        ScreenshotRecorder.takeScreenshot(game.getFramebuffer(), image -> {
            int[] pixels;
            try (image) {
                pixels = crop(image);
            }
            // JPEG encoding happens off the render thread.
            Thread.ofVirtual().start(() -> {
                byte[] frame = null;
                try {
                    frame = VideoCodec.encode(pixels);
                } catch (IOException ignored) {
                }
                byte[] result = frame;
                game.execute(() -> {
                    busy = false;
                    if (result == null || current != session || sink == null) return;
                    LOCAL.show(result);
                    sink.accept(result);
                });
            });
        });
    }

    /** Portrait crop from the middle; leaves out the hotbar, the chat and the phone itself. */
    private static int[] crop(NativeImage image) {
        int height = (int) (image.getHeight() * 0.74f);
        int width = Math.min(image.getWidth(), height * VideoCodec.WIDTH / VideoCodec.HEIGHT);
        int left = (image.getWidth() - width) / 2, top = (int) (image.getHeight() * 0.08f);
        int[] pixels = new int[VideoCodec.WIDTH * VideoCodec.HEIGHT];
        for (int y = 0; y < VideoCodec.HEIGHT; y++) {
            for (int x = 0; x < VideoCodec.WIDTH; x++) {
                pixels[y * VideoCodec.WIDTH + x] = image.getColorArgb(
                        left + x * width / VideoCodec.WIDTH, top + y * height / VideoCodec.HEIGHT) | 0xFF000000;
            }
        }
        return pixels;
    }

    /** A texture that shows the newest frame. */
    public static final class Screen {
        private final Identifier id;
        private NativeImageBackedTexture texture;
        private long updated;

        private Screen(String path) { id = RetroPhone.id(path); }

        /** Null while there is no recent picture (camera off on the other side). */
        public Identifier texture() {
            return texture != null && System.currentTimeMillis() - updated < 1500 ? id : null;
        }

        public void show(byte[] jpeg) {
            int[] pixels = VideoCodec.decode(jpeg);
            if (pixels == null) return;
            if (texture == null) {
                texture = new NativeImageBackedTexture(id::toString,
                        new NativeImage(VideoCodec.WIDTH, VideoCodec.HEIGHT, false));
                MinecraftClient.getInstance().getTextureManager().registerTexture(id, texture);
            }
            NativeImage image = texture.getImage();
            for (int i = 0; i < pixels.length; i++) {
                image.setColorArgb(i % VideoCodec.WIDTH, i / VideoCodec.WIDTH, pixels[i]);
            }
            texture.upload();
            updated = System.currentTimeMillis();
        }

        public void clear() { updated = 0; }
    }

    private Video() {}
}
