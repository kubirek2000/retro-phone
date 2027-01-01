package com.example.retrophone.mixin;

import com.example.retrophone.client.input.PhoneInput;
import net.minecraft.client.Keyboard;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public class KeyboardMixin {
    @Inject(method = "onKey", at = @At("HEAD"), cancellable = true)
    private void retrophone$onKey(long window, int action, KeyInput input, CallbackInfo ci) {
        if (PhoneInput.onKey(window, action, input)) ci.cancel();
    }

    @Inject(method = "onChar", at = @At("HEAD"), cancellable = true)
    private void retrophone$onChar(long window, CharInput input, CallbackInfo ci) {
        if (PhoneInput.onChar(window, input)) ci.cancel();
    }
}
