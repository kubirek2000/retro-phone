package com.example.retrophone.client.app;

import com.example.retrophone.client.data.PhotoStore;
import com.example.retrophone.client.ui.Ui;
import net.minecraft.client.gl.RenderPipelines;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** 2x3 grid, fullscreen view and delete. */
final class GalleryApp implements App {
    private static final int PER_PAGE = 6;
    private List<Path> photos = new ArrayList<>();
    private int page;
    private int viewing = -1;

    @Override
    public String title() { return "PHOTOS"; }

    @Override
    public void onOpen() {
        refresh();
        viewing = -1;
    }

    private void refresh() {
        photos = PhotoStore.list();
        page = Math.clamp(page, 0, Math.max(0, (photos.size() - 1) / PER_PAGE));
    }

    @Override
    public void tick() {
        // A photo may arrive while the gallery is open.
        if (viewing < 0 && System.currentTimeMillis() % 1000 < 50) refresh();
    }

    @Override
    public void render(Ui ui, int x, int y, int w, int h) {
        if (photos.isEmpty()) {
            ui.centered("No photos yet", x, y + 60, w);
            return;
        }
        if (viewing >= 0 && viewing < photos.size()) {
            draw(ui, photos.get(viewing), x, y + 2, w, h - 22);
            ui.button("Delete", x + 4, y + h - 17, w / 2 - 8, 15, () -> {
                PhotoStore.delete(photos.get(viewing));
                viewing = -1;
                refresh();
            });
            ui.button("Grid", x + w / 2 + 4, y + h - 17, w / 2 - 8, 15, () -> viewing = -1);
            return;
        }
        int cellW = w / 2, cellH = (h - 18) / 3;
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < photos.size(); i++) {
            int index = page * PER_PAGE + i;
            int cx = x + (i % 2) * cellW, cy = y + (i / 2) * cellH;
            draw(ui, photos.get(index), cx + 2, cy + 2, cellW - 4, cellH - 4);
            ui.area(cx, cy, cellW, cellH, () -> viewing = index);
        }
        ui.button("<", x + 4, y + h - 15, 24, 13, () -> turn(-1));
        ui.centered((page + 1) + "/" + ((photos.size() - 1) / PER_PAGE + 1), x, y + h - 12, w);
        ui.button(">", x + w - 28, y + h - 15, 24, 13, () -> turn(1));
    }

    /** Draws a photo fitted into the box without distortion. */
    private void draw(Ui ui, Path file, int x, int y, int w, int h) {
        PhotoStore.Photo photo = PhotoStore.texture(file);
        if (photo == null) {
            ui.centered("?", x, y + h / 2, w);
            return;
        }
        float fit = Math.min(w / (float) photo.width(), h / (float) photo.height());
        int dw = Math.max(1, (int) (photo.width() * fit)), dh = Math.max(1, (int) (photo.height() * fit));
        ui.context.drawTexture(RenderPipelines.GUI_TEXTURED, photo.texture(), x + (w - dw) / 2,
                y + (h - dh) / 2, 0f, 0f, dw, dh, photo.width(), photo.height(), photo.width(), photo.height());
    }

    private void turn(int step) {
        if (viewing >= 0) viewing = Math.floorMod(viewing + step, Math.max(1, photos.size()));
        else page = Math.clamp(page + step, 0, Math.max(0, (photos.size() - 1) / PER_PAGE));
    }

    @Override
    public boolean onKey(int key, int modifiers) {
        if (key != Keys.LEFT && key != Keys.RIGHT) return false;
        turn(key == Keys.LEFT ? -1 : 1);
        return true;
    }

    @Override
    public boolean onBack() {
        if (viewing < 0) return false;
        viewing = -1;
        return true;
    }
}
