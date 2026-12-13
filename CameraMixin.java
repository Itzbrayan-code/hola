package com.legendaryssj.mixin;

import com.legendaryssj.client.CutsceneClient;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private float yaw;
    @Shadow private float pitch;

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    /** Temblor de cámara durante la cinemática. */
    @Inject(method = "update", at = @At("TAIL"))
    private void legendaryssj$shake(BlockView area, Entity focusedEntity, boolean thirdPerson, boolean inverseView,
                                    float tickDelta, CallbackInfo ci) {
        float s = CutsceneClient.shake(tickDelta);
        if (s <= 0f) return;
        double n = System.nanoTime() * 1.0e-9;
        float dy = (float) (Math.sin(n * 47.3) + 0.5 * Math.sin(n * 91.7)) * s * 0.7f;
        float dp = (float) (Math.sin(n * 53.1 + 1.0) + 0.5 * Math.sin(n * 83.3)) * s * 0.7f;
        this.setRotation(this.yaw + dy, this.pitch + dp);
    }
}
