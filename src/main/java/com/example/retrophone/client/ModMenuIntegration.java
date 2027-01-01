package com.example.retrophone.client;

import com.example.retrophone.client.data.PhoneData;
import com.example.retrophone.client.net.RelayService;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Only loaded when Mod Menu is installed. */
public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ConfigScreen::new;
    }

    private static final class ConfigScreen extends Screen {
        private final Screen parent;
        private TextFieldWidget address;
        private TextFieldWidget password;

        ConfigScreen(Screen parent) {
            super(Text.literal("Retro Phone"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            addDrawableChild(ButtonWidget.builder(themeText(), button -> {
                PhoneData.get().darkTheme = !PhoneData.get().darkTheme;
                button.setMessage(themeText());
            }).dimensions(width / 2 - 100, height / 2 - 74, 200, 20).build());
            addDrawableChild(ButtonWidget.builder(volumeText(), button -> {
                int next = (Math.round(PhoneData.get().volume * 4) + 1) % 5;
                PhoneData.get().volume = next / 4f;
                button.setMessage(volumeText());
            }).dimensions(width / 2 - 100, height / 2 - 50, 200, 20).build());
            PhoneData.Data data = PhoneData.get();
            address = field(height / 2 + 24, "Relay address", data.relayUrl);
            password = field(height / 2 + 60, "Relay password", data.relayPassword);
            addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close())
                    .dimensions(width / 2 - 100, height / 2 + 108, 200, 20).build());
        }

        private TextFieldWidget field(int y, String label, String value) {
            TextFieldWidget field = new TextFieldWidget(textRenderer, width / 2 - 100, y, 200, 18, Text.literal(label));
            field.setMaxLength(100);
            field.setText(value);
            return addDrawableChild(field);
        }

        private static Text themeText() {
            return Text.literal("Theme: " + (PhoneData.get().darkTheme ? "Dark" : "Classic grey"));
        }

        private static Text volumeText() {
            return Text.literal("Phone volume: " + Math.round(PhoneData.get().volume * 100) + "%");
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            super.render(context, mouseX, mouseY, delta);
            context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 100, 0xFFFFFFFF);
            context.drawTextWithShadow(textRenderer, "Relay address, e.g. name.onrender.com", width / 2 - 100, height / 2 + 13, 0xFFAAAAAA);
            context.drawTextWithShadow(textRenderer, "Relay password", width / 2 - 100, height / 2 + 49, 0xFFAAAAAA);
        }

        @Override
        public void close() {
            saveRelay();
            PhoneData.save();
            client.setScreen(parent);
        }

        private void saveRelay() {
            PhoneData.Data data = PhoneData.get();
            String value = address.getText().trim();
            boolean changed = !value.equals(data.relayUrl) || !password.getText().equals(data.relayPassword);
            data.relayUrl = value;
            data.relayPassword = password.getText();
            if (changed) RelayService.disconnect(); // reconnects on the next tick in a world
        }
    }
}
