package com.example.retrophone.client.data;

import com.example.retrophone.RetroPhone;
import com.example.retrophone.client.notification.NotificationManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Photos are PNG crops of the camera viewfinder, stored in config/retrophone/photos. */
public final class PhotoStore {
    public record Photo(Identifier texture, int width, int height) {}

    /** Viewfinder rectangle in scaled GUI pixels, or null if no capture is pending. */
    private static int[] pending;
    private static final Map<Path, Photo> TEXTURES = new HashMap<>();
    private static int nextTexture;

    private static Path directory() { return PhoneData.directory().resolve("photos"); }

    public static void requestCapture(int x, int y, int width, int height) {
        pending = new int[]{x, y, width, height};
    }

    /** At tick time the framebuffer still holds the last rendered frame, viewfinder included. */
    public static void tick(MinecraftClient client) {
        if (pending == null) return;
        int[] area = pending;
        pending = null;
        double scale = client.getWindow().getScaleFactor();
        ScreenshotRecorder.takeScreenshot(client.getFramebuffer(), image -> {
            try (image) {
                save(image, (int) (area[0] * scale), (int) (area[1] * scale),
                        (int) (area[2] * scale), (int) (area[3] * scale));
                client.execute(() -> NotificationManager.get().notifyPhotoSaved());
            } catch (IOException | RuntimeException e) {
                client.execute(() -> NotificationManager.get().notifySystem("Camera", "Could not save photo"));
            }
        });
    }

    private static void save(NativeImage source, int x, int y, int width, int height) throws IOException {
        int left = Math.clamp(x, 0, source.getWidth() - 1);
        int top = Math.clamp(y, 0, source.getHeight() - 1);
        int w = Math.clamp(width, 1, source.getWidth() - left);
        int h = Math.clamp(height, 1, source.getHeight() - top);
        try (NativeImage crop = new NativeImage(w, h, false)) {
            for (int px = 0; px < w; px++) {
                for (int py = 0; py < h; py++) {
                    crop.setColorArgb(px, py, source.getColorArgb(left + px, top + py) | 0xFF000000);
                }
            }
            Files.createDirectories(directory());
            crop.writeTo(directory().resolve("photo_" + System.currentTimeMillis() + ".png"));
        }
    }

    /** Newest first. */
    public static List<Path> list() {
        if (!Files.isDirectory(directory())) return new ArrayList<>();
        try (Stream<Path> files = Files.list(directory())) {
            return new ArrayList<>(files.filter(p -> p.toString().endsWith(".png"))
                    .sorted(Comparator.reverseOrder()).toList());
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }

    /** Loads a photo into a texture once and caches it. Returns null for unreadable files. */
    public static Photo texture(Path file) {
        if (TEXTURES.containsKey(file)) return TEXTURES.get(file);
        Photo photo = null;
        try (InputStream in = Files.newInputStream(file)) {
            NativeImage image = NativeImage.read(in);
            Identifier id = RetroPhone.id("photo/" + nextTexture++);
            MinecraftClient.getInstance().getTextureManager()
                    .registerTexture(id, new NativeImageBackedTexture(id::toString, image));
            photo = new Photo(id, image.getWidth(), image.getHeight());
        } catch (IOException | RuntimeException e) {
            System.err.println("[retrophone] Unreadable photo " + file);
        }
        TEXTURES.put(file, photo);
        return photo;
    }

    public static void delete(Path file) {
        Photo photo = TEXTURES.remove(file);
        if (photo != null) MinecraftClient.getInstance().getTextureManager().destroyTexture(photo.texture());
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            System.err.println("[retrophone] Could not delete " + file);
        }
    }

    public static void deleteAll() {
        list().forEach(PhotoStore::delete);
    }

    private PhotoStore() {}
}
