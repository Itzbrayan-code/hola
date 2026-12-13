package com.legendaryssj.mixin;

import com.legendaryssj.client.CutsceneClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    /** Zoom / "punch" de FOV durante la cinemática. */
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void legendaryssj$fov(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Double> cir) {
        if (CutsceneClient.active()) {
            cir.setReturnValue(cir.getReturnValue() + CutsceneClient.fovOffset(tickDelta));
        }
    }
}
