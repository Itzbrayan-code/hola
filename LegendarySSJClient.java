package com.legendaryssj.client;

import com.legendaryssj.StatePayload;
import com.legendaryssj.TransformPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class LegendarySSJClient implements ClientModInitializer {
    public static KeyBinding TRANSFORM_KEY;

    @Override
    public void onInitializeClient() {
        TRANSFORM_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.legendaryssj.transform",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_V,
                "key.category.legendaryssj"));

        // Estado enviado por el servidor
        ClientPlayNetworking.registerGlobalReceiver(StatePayload.ID, (payload, context) -> {
            MinecraftClient mc = context.client();
            boolean self = mc.player != null && mc.player.getUuid().equals(payload.uuid());
            switch (payload.mode()) {
                case StatePayload.CUTSCENE -> {
                    if (self) CutsceneClient.start(mc);
                }
                case StatePayload.ACTIVE -> ClientState.TRANSFORMED.add(payload.uuid());
                default -> {
                    ClientState.TRANSFORMED.remove(payload.uuid());
                    if (self) CutsceneClient.end(mc);
                }
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (TRANSFORM_KEY.wasPressed()) {
                if (client.player != null) {
                    ClientPlayNetworking.send(new TransformPayload());
                }
            }
            CutsceneClient.tick(client);
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClientState.TRANSFORMED.clear();
            CutsceneClient.end(client);
        });

        // Efectos de "edit": barras de cine, flashes, rayos de energía, título...
        HudRenderCallback.EVENT.register(CutsceneClient::render);

        // Pelo verde + aura en el modelo del jugador
        EntityModelLayerRegistry.registerModelLayer(HairFeatureRenderer.LAYER, HairFeatureRenderer::createModelData);
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerEntityRenderer playerRenderer) {
                helper.register(new HairFeatureRenderer(playerRenderer, context.getEntityModels()));
            }
        });
    }
}
