package com.example.retrophone.mixin;

import com.example.retrophone.client.input.PhoneInput;
import net.minecraft.client.Mouse;
import net.minecraft.client.input.MouseInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class MouseMixin {
    @Inject(method = "onMouseButton", at = @At("HEAD"), cancellable = true)
    private void retrophone$onButton(long window, MouseInput input, int action, CallbackInfo ci) {
        if (PhoneInput.onMouseButton(window, input.button(), action)) ci.cancel();
    }

    @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
    private void retrophone$onScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (PhoneInput.onScroll(window, vertical)) ci.cancel();
    }
}
