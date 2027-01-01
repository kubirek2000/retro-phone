package com.example.retrophone.client;

import com.example.retrophone.client.data.PhoneData;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Only loaded when Mod Menu is installed. */
public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ConfigScreen::new;
    }

    private static final class ConfigScreen extends Screen {
        private final Screen parent;

        ConfigScreen(Screen parent) {
            super(Text.literal("Retro Phone"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            addDrawableChild(ButtonWidget.builder(themeText(), button -> {
                PhoneData.get().darkTheme = !PhoneData.get().darkTheme;
                button.setMessage(themeText());
            }).dimensions(width / 2 - 100, height / 2 - 34, 200, 20).build());
            addDrawableChild(ButtonWidget.builder(volumeText(), button -> {
                int next = (Math.round(PhoneData.get().volume * 4) + 1) % 5;
                PhoneData.get().volume = next / 4f;
                button.setMessage(volumeText());
            }).dimensions(width / 2 - 100, height / 2 - 10, 200, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close())
                    .dimensions(width / 2 - 100, height / 2 + 24, 200, 20).build());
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
            context.drawCenteredTextWithShadow(textRenderer, title, width / 2, height / 2 - 60, 0xFFFFFFFF);
        }

        @Override
        public void close() {
            PhoneData.save();
            client.setScreen(parent);
        }
    }
}
