package com.legendaryssj;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

import java.util.*;

public final class TransformManager {
    /** Duración de la cinemática en ticks (150 = 7.5 s). Debe coincidir con CutsceneClient.DURATION. */
    public static final int CUTSCENE_LEN = 150;
    /** Tick en el que ocurre la transformación real. */
    public static final int TRANSFORM_TICK = 60;

    private static final Set<UUID> TRANSFORMED = new HashSet<>();
    private static final Map<UUID, Integer> CUTSCENE = new HashMap<>();

    private static final String TEAM_NAME = "lssj_green";

    private static final Identifier ID_SCALE = Identifier.of(LegendarySSJ.MOD_ID, "ssj_scale");
    private static final Identifier ID_HEALTH = Identifier.of(LegendarySSJ.MOD_ID, "ssj_health");
    private static final Identifier ID_DAMAGE = Identifier.of(LegendarySSJ.MOD_ID, "ssj_damage");
    private static final Identifier ID_SPEED = Identifier.of(LegendarySSJ.MOD_ID, "ssj_speed");

    private static final DustParticleEffect GREEN = new DustParticleEffect(new Vector3f(0.30f, 1.0f, 0.20f), 1.6f);
    private static final DustParticleEffect YELLOW = new DustParticleEffect(new Vector3f(0.85f, 1.0f, 0.25f), 1.3f);

    private TransformManager() {}

    // ------------------------------------------------------------------ entrada

    public static void toggle(ServerPlayerEntity p) {
        UUID id = p.getUuid();
        if (CUTSCENE.containsKey(id)) return; // ya está en plena transformación
        if (TRANSFORMED.contains(id)) {
            play(p, SoundEvents.BLOCK_BEACON_DEACTIVATE, 1.5f, 0.6f);
            revert(p, true);
        } else {
            startCutscene(p);
        }
    }

    public static void onJoin(ServerPlayerEntity joined, MinecraftServer server) {
        // limpia restos (equipo/atributos) por si el servidor se cerró en mitad de la transformación
        cleanup(joined);
        for (UUID id : TRANSFORMED) {
            ServerPlayNetworking.send(joined, new StatePayload(id, StatePayload.ACTIVE));
        }
    }

    public static void onLeave(ServerPlayerEntity p, MinecraftServer server) {
        revert(p, false);
    }

    // ------------------------------------------------------------------ cinemática

    private static void startCutscene(ServerPlayerEntity p) {
        CUTSCENE.put(p.getUuid(), 0);
        MinecraftServer server = p.getServer();
        broadcast(server, new StatePayload(p.getUuid(), StatePayload.CUTSCENE));

        // Flota en el aire, inmóvil e invulnerable-ish durante la cinemática
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 100, 0, false, false, false));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 300, 0, false, false, false));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, CUTSCENE_LEN, 6, false, false, false));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, CUTSCENE_LEN + 20, 4, false, false, false));
    }

    public static void tick(MinecraftServer server) {
        // 1) cinemáticas en curso
        for (UUID id : new ArrayList<>(CUTSCENE.keySet())) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
            if (p == null || !p.isAlive()) {
                CUTSCENE.remove(id);
                continue;
            }
            int t = CUTSCENE.get(id) + 1;
            CUTSCENE.put(id, t);
            cutsceneStep(p, t);
            if (t >= CUTSCENE_LEN) CUTSCENE.remove(id);
        }

        // 2) aura de los transformados
        int ticks = server.getTicks();
        for (UUID id : TRANSFORMED) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
            if (p == null || !p.isAlive()) continue;
            ServerWorld w = p.getServerWorld();
            double h = p.getHeight();
            double wd = p.getWidth();
            w.spawnParticles(GREEN, p.getX(), p.getY() + h * 0.5, p.getZ(), 5, wd * 0.7, h * 0.5, wd * 0.7, 0.02);
            if (ticks % 2 == 0) {
                w.spawnParticles(YELLOW, p.getX(), p.getY() + h * 0.6, p.getZ(), 2, wd * 0.6, h * 0.5, wd * 0.6, 0.02);
            }
            if (ticks % 3 == 0) {
                w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + h * 0.5, p.getZ(), 2, wd, h * 0.5, wd, 0.4);
            }
            if (ticks % 40 == 0) {
                play(p, SoundEvents.BLOCK_BEACON_AMBIENT, 0.8f, 0.5f);
            }
        }
    }

    private static void cutsceneStep(ServerPlayerEntity p, int t) {
        ServerWorld w = p.getServerWorld();
        Vec3d pos = p.getPos();

        if (t == 1) {
            play(p, SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 1.5f, 0.5f);
        }

        if (t < TRANSFORM_TICK) {
            // latido que se acelera
            int beat = t < 30 ? 20 : 10;
            if (t % beat == 5) play(p, SoundEvents.ENTITY_WARDEN_HEARTBEAT, 2.0f, 0.8f);

            // espiral de energía que converge hacia el jugador
            double prog = t / (double) TRANSFORM_TICK;
            double r = 3.2 * (1.0 - prog) + 0.5;
            for (int i = 0; i < 6; i++) {
                double a = t * 0.45 + i * Math.PI / 3.0;
                w.spawnParticles(GREEN, pos.x + Math.cos(a) * r, pos.y + 0.2 + prog * 2.2, pos.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
            w.spawnParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y + 1.0, pos.z, 1 + t / 15, 0.6, 1.0, 0.6, 0.3);
        }

        // relámpagos cosméticos que anuncian el poder
        if (t == 30) lightning(w, pos.add(4, 0, 2), p);
        if (t == 45) lightning(w, pos.add(-4, 0, 3), p);
        if (t == 55) lightning(w, pos.add(2, 0, -5), p);

        if (t == TRANSFORM_TICK) {
            applyTransformation(p);
            lightning(w, pos, p);
            play(p, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 3.0f, 0.7f);
            play(p, SoundEvents.ENTITY_WITHER_SPAWN, 2.0f, 1.2f);
            play(p, SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 2.0f, 0.8f);
            w.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y + 1.0, pos.z, 3, 0.8, 0.8, 0.8, 0);
            w.spawnParticles(ParticleTypes.FLASH, pos.x, pos.y + 1.0, pos.z, 1, 0, 0, 0, 0);
        }

        // onda expansiva
        if (t > TRANSFORM_TICK && t <= TRANSFORM_TICK + 25) {
            double r = (t - TRANSFORM_TICK) * 0.9;
            for (int i = 0; i < 36; i++) {
                double a = i * Math.PI * 2.0 / 36.0;
                w.spawnParticles(ParticleTypes.CLOUD, pos.x + Math.cos(a) * r, pos.y + 0.2, pos.z + Math.sin(a) * r, 1, 0, 0.05, 0, 0.02);
                if (i % 3 == 0) {
                    w.spawnParticles(GREEN, pos.x + Math.cos(a) * r, pos.y + 0.4, pos.z + Math.sin(a) * r, 1, 0, 0.1, 0, 0);
                }
            }
        }
        if (t == 100) {
            play(p, SoundEvents.BLOCK_END_PORTAL_SPAWN, 1.0f, 1.5f);
        }
    }

    private static void lightning(ServerWorld w, Vec3d at, ServerPlayerEntity p) {
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(w);
        if (bolt != null) {
            bolt.refreshPositionAfterTeleport(at);
            bolt.setCosmetic(true); // sin daño ni fuego
            w.spawnEntity(bolt);
        }
    }

    // ------------------------------------------------------------------ transformación

    private static void applyTransformation(ServerPlayerEntity p) {
        TRANSFORMED.add(p.getUuid());

        addMod(p, EntityAttributes.GENERIC_SCALE, ID_SCALE, 0.4, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        addMod(p, EntityAttributes.GENERIC_MAX_HEALTH, ID_HEALTH, 20.0, EntityAttributeModifier.Operation.ADD_VALUE);
        addMod(p, EntityAttributes.GENERIC_ATTACK_DAMAGE, ID_DAMAGE, 10.0, EntityAttributeModifier.Operation.ADD_VALUE);
        addMod(p, EntityAttributes.GENERIC_MOVEMENT_SPEED, ID_SPEED, 0.4, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        p.setHealth(p.getMaxHealth());

        int inf = StatusEffectInstance.INFINITE;
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, inf, 3, false, false, true));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, inf, 1, false, false, true));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, inf, 2, false, false, true));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, inf, 1, false, false, true));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, inf, 1, false, false, true));
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, inf, 0, false, false, false));

        joinGreenTeam(p);

        p.sendMessage(Text.translatable("msg.legendaryssj.on").formatted(Formatting.GREEN, Formatting.BOLD), true);
        broadcast(p.getServer(), new StatePayload(p.getUuid(), StatePayload.ACTIVE));
    }

    /** Vuelve a la forma normal. */
    public static void revert(ServerPlayerEntity p, boolean notify) {
        UUID id = p.getUuid();
        boolean was = TRANSFORMED.remove(id);
        boolean inCutscene = CUTSCENE.remove(id) != null;
        if (!was && !inCutscene) return;

        cleanup(p);
        if (inCutscene) {
            p.removeStatusEffect(StatusEffects.LEVITATION);
            p.removeStatusEffect(StatusEffects.SLOWNESS);
        }
        if (notify) {
            p.sendMessage(Text.translatable("msg.legendaryssj.off").formatted(Formatting.GRAY), true);
        }
        MinecraftServer server = p.getServer();
        if (server != null) broadcast(server, new StatePayload(id, StatePayload.REVERT));
    }

    /** Quita atributos, efectos y equipo verde (idempotente). */
    private static void cleanup(ServerPlayerEntity p) {
        removeMod(p, EntityAttributes.GENERIC_SCALE, ID_SCALE);
        removeMod(p, EntityAttributes.GENERIC_MAX_HEALTH, ID_HEALTH);
        removeMod(p, EntityAttributes.GENERIC_ATTACK_DAMAGE, ID_DAMAGE);
        removeMod(p, EntityAttributes.GENERIC_MOVEMENT_SPEED, ID_SPEED);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());

        p.removeStatusEffect(StatusEffects.STRENGTH);
        p.removeStatusEffect(StatusEffects.SPEED);
        p.removeStatusEffect(StatusEffects.RESISTANCE);
        p.removeStatusEffect(StatusEffects.JUMP_BOOST);
        p.removeStatusEffect(StatusEffects.REGENERATION);
        p.removeStatusEffect(StatusEffects.GLOWING);

        leaveGreenTeam(p);
    }

    // ------------------------------------------------------------------ utilidades

    private static void addMod(ServerPlayerEntity p, RegistryEntry<EntityAttribute> attr, Identifier id,
                               double value, EntityAttributeModifier.Operation op) {
        EntityAttributeInstance inst = p.getAttributeInstance(attr);
        if (inst != null && !inst.hasModifier(id)) {
            inst.addTemporaryModifier(new EntityAttributeModifier(id, value, op));
        }
    }

    private static void removeMod(ServerPlayerEntity p, RegistryEntry<EntityAttribute> attr, Identifier id) {
        EntityAttributeInstance inst = p.getAttributeInstance(attr);
        if (inst != null) inst.removeModifier(id);
    }

    /** El contorno brillante (Glowing) sale verde si el jugador está en un equipo verde. */
    private static void joinGreenTeam(ServerPlayerEntity p) {
        MinecraftServer server = p.getServer();
        if (server == null) return;
        Scoreboard sb = server.getScoreboard();
        Team team = sb.getTeam(TEAM_NAME);
        if (team == null) {
            team = sb.addTeam(TEAM_NAME);
            team.setColor(Formatting.GREEN);
        }
        String name = p.getNameForScoreboard();
        if (sb.getScoreHolderTeam(name) == null) {
            sb.addScoreHolderToTeam(name, team);
        }
    }

    private static void leaveGreenTeam(ServerPlayerEntity p) {
        MinecraftServer server = p.getServer();
        if (server == null) return;
        Scoreboard sb = server.getScoreboard();
        Team team = sb.getTeam(TEAM_NAME);
        if (team == null) return;
        String name = p.getNameForScoreboard();
        if (sb.getScoreHolderTeam(name) == team) {
            sb.removeScoreHolderFromTeam(name, team);
        }
    }

    private static void play(ServerPlayerEntity p, SoundEvent sound, float volume, float pitch) {
        p.getServerWorld().playSound(null, p.getX(), p.getY(), p.getZ(), sound, SoundCategory.PLAYERS, volume, pitch);
    }

    private static void broadcast(MinecraftServer server, StatePayload payload) {
        if (server == null) return;
        for (ServerPlayerEntity pl : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(pl, payload);
        }
    }
}
