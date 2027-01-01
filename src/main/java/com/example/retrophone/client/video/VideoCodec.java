package com.example.retrophone.client.video;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import javax.imageio.IIOImage;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** One video frame is a small JPEG of fixed size. No Minecraft classes, so it can be tested alone. */
public final class VideoCodec {
    public static final int WIDTH = 120, HEIGHT = 200, MAX_BYTES = 14000;

    /** @param rgb WIDTH * HEIGHT pixels, row by row. Returns null if even low quality is too big. */
    public static byte[] encode(int[] rgb) throws IOException {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, WIDTH, HEIGHT, rgb, 0, WIDTH);
        for (float quality : new float[]{0.6f, 0.4f, 0.2f}) {
            ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (MemoryCacheImageOutputStream out = new MemoryCacheImageOutputStream(bytes)) {
                writer.setOutput(out);
                ImageWriteParam parameters = writer.getDefaultWriteParam();
                parameters.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                parameters.setCompressionQuality(quality);
                writer.write(null, new IIOImage(image, null, null), parameters);
            } finally {
                writer.dispose();
            }
            if (bytes.size() <= MAX_BYTES) return bytes.toByteArray();
        }
        return null;
    }

    /** Returns ARGB pixels, or null for anything that is not a JPEG of exactly the expected size. */
    public static int[] decode(byte[] data) {
        if (data.length > MAX_BYTES) return null;
        ImageReader reader = ImageIO.getImageReadersByFormatName("jpg").next();
        try (ImageInputStream in = new MemoryCacheImageInputStream(new ByteArrayInputStream(data))) {
            reader.setInput(in);
            // Check the size before decoding, so a crafted header cannot allocate a huge image.
            if (reader.getWidth(0) != WIDTH || reader.getHeight(0) != HEIGHT) return null;
            return reader.read(0).getRGB(0, 0, WIDTH, HEIGHT, null, 0, WIDTH);
        } catch (IOException | RuntimeException e) {
            return null;
        } finally {
            reader.dispose();
        }
    }

    private VideoCodec() {}
}
