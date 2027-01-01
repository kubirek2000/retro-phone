package com.example.retrophone.client.app;

import com.example.retrophone.client.call.CallClient;
import com.example.retrophone.client.ui.CallControls;
import com.example.retrophone.client.ui.Ui;
import com.example.retrophone.client.video.Video;
import com.example.retrophone.client.video.VideoCodec;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.util.Identifier;

/** Contact list, ringing screens and the video call itself. */
final class CallApp implements App {
    private final AppManager manager;
    private int scroll;

    CallApp(AppManager manager) { this.manager = manager; }

    @Override
    public String title() { return "VIDEO"; }

    @Override
    public void render(Ui ui, int x, int y, int w, int h) {
        CallClient call = CallClient.get();
        switch (call.state()) {
            case IDLE -> {
                ui.centered(Ui.trim(ui.font, call.status(), w), x, y + 2, w);
                ContactList.render(ui, x, y + 14, w, h - 14, scroll, (contact, cx, cy, cw) -> {
                    if (contact.online()) {
                        ui.button("Call", cx + cw - 30, cy, 30, 14, Ui.GREEN, () -> call.call(contact));
                    }
                });
            }
            case ACTIVE -> renderVideo(ui, call, x, y, w, h);
            default -> {
                // FaceTime-style ringing/dialing screen: dark glass backdrop, big round avatar centred.
                ui.fill(x, y, w, h, 0xFF11131B);
                ui.circleAvatar(call.peer().name(), true, x + w / 2, y + h / 2 - 34, 56);
                ui.centered(Ui.trim(ui.font, call.peer().name(), w), x, y + h / 2 + 2, w);
                ui.centered(Ui.trim(ui.font, call.status(), w), x, y + h / 2 + 13, w);
                if (call.isRinging()) {
                    CallControls.round(ui, CallControls.HANG_UP, "decline", x + w / 4, y + h - 34, Ui.RED,
                            () -> call.answer(false));
                    CallControls.round(ui, CallControls.ACCEPT, "accept", x + w * 3 / 4, y + h - 34, Ui.GREEN,
                            () -> call.answer(true));
                } else {
                    CallControls.round(ui, CallControls.HANG_UP, "end", x + w / 2, y + h - 34, Ui.RED,
                            call::hangUp);
                }
            }
        }
    }

    private void renderVideo(Ui ui, CallClient call, int x, int y, int w, int h) {
        ui.fill(x, y, w, h, 0xFF15171F);
        Identifier remote = Video.REMOTE.texture();
        if (remote != null) {
            picture(ui, remote, x, y, w, h);
        } else {
            ui.circleAvatar(call.peer().name(), true, x + w / 2, y + 78, 48);
            white(ui, "camera off", x, y + 110, w);
        }

        // Glass bar behind the name/timer so they stay readable over the video feed.
        ui.glass(x, y, w, 22);
        white(ui, Ui.trim(ui.font, call.peer().name(), w - 44), x - 16, y + 4, w);
        long s = call.seconds();
        white(ui, String.format("%02d:%02d", s / 60, s % 60), x - 16, y + 15, w);

        // Your own picture in the corner - bigger and with a brighter frame so it is easy to see.
        Video.Camera camera = Video.camera();
        if (camera != Video.Camera.OFF) {
            int pw = 52, ph = pw * VideoCodec.HEIGHT / VideoCodec.WIDTH;
            ui.roundedRect(x + w - pw - 6, y + 25, pw + 3, ph + 3, 0xFFE8EAF0);
            ui.fill(x + w - pw - 5, y + 26, pw + 1, ph + 1, 0xFF000000);
            Identifier local = Video.LOCAL.texture();
            if (local != null) {
                picture(ui, local, x + w - pw - 4, y + 27, pw, ph);
            } else {
                white(ui, "...", x + w - pw - 4, y + 27 + ph / 2 - 4, pw);
            }
        }

        // Glass bar behind the bottom row of round controls.
        ui.glass(x, y + h - 70, w, 70);
        int row = y + h - 66, step = w / 5;
        CallControls.round(ui, CallControls.MIC, "mute", x + step / 2, row,
                call.isMuted() ? Ui.RED : 0xAA4A4F5C, call::toggleMute);
        CallControls.round(ui, CallControls.SPEAKER, "sound", x + step / 2 + step, row,
                call.isSpeakerOn() ? 0xAA4A4F5C : Ui.RED, call::toggleSpeaker);
        CallControls.round(ui, CallControls.CAMERA, "cam", x + step / 2 + step * 2, row,
                camera == Video.Camera.OFF ? 0xAA4A4F5C : Ui.BLUE, call::toggleCamera);
        CallControls.round(ui, CallControls.FLIP, "flip", x + step / 2 + step * 3, row,
                0xAA4A4F5C, call::flipCamera);
        CallControls.round(ui, CallControls.CHAT, "sms", x + step / 2 + step * 4, row,
                0xAA4A4F5C, () -> manager.openConversation(call.peer()));
        CallControls.round(ui, CallControls.HANG_UP, "end", x + w / 2, y + h - 32, Ui.RED, call::hangUp);
    }

    private static void white(Ui ui, String text, int x, int y, int w) {
        ui.context.drawText(ui.font, text, x + (w - ui.font.getWidth(text)) / 2, y, 0xFFFFFFFF, true);
    }

    /** Fills the box with the frame, cutting off what does not fit. */
    private static void picture(Ui ui, Identifier texture, int x, int y, int w, int h) {
        float fit = Math.max(w / (float) VideoCodec.WIDTH, h / (float) VideoCodec.HEIGHT);
        int regionW = Math.round(w / fit), regionH = Math.round(h / fit);
        ui.context.drawTexture(RenderPipelines.GUI_TEXTURED, texture, x, y,
                (VideoCodec.WIDTH - regionW) / 2f, (VideoCodec.HEIGHT - regionH) / 2f, w, h,
                regionW, regionH, VideoCodec.WIDTH, VideoCodec.HEIGHT);
    }

    @Override
    public boolean onKey(int key, int modifiers) {
        if (key == Keys.UP || key == Keys.DOWN) {
            if (CallClient.get().state() != CallClient.State.IDLE) return false;
            onScroll(key == Keys.UP ? 1 : -1);
            return true;
        }
        if (key == Keys.ENTER && CallClient.get().isRinging()) {
            CallClient.get().answer(true);
            return true;
        }
        return false;
    }

    @Override
    public void onScroll(double amount) {
        scroll = Math.clamp(scroll - (int) Math.signum(amount), 0, CallClient.contacts().size() - 1);
    }
}
