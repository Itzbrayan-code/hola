package com.legendaryssj;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;

public class LegendarySSJ implements ModInitializer {
    public static final String MOD_ID = "legendaryssj";

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(TransformPayload.ID, TransformPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(StatePayload.ID, StatePayload.CODEC);

        // El cliente pulsó V
        ServerPlayNetworking.registerGlobalReceiver(TransformPayload.ID,
                (payload, context) -> TransformManager.toggle(context.player()));

        ServerTickEvents.END_SERVER_TICK.register(TransformManager::tick);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                TransformManager.onJoin(handler.player, server));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                TransformManager.onLeave(handler.player, server));

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayerEntity p) {
                TransformManager.revert(p, false);
            }
        });
    }
}
