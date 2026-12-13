package com.legendaryssj.client;

import com.legendaryssj.LegendarySSJ;
import net.minecraft.client.model.*;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.model.EntityModelLoader;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/**
 * Dibuja, solo en jugadores transformados:
 *  - el pelo verde puntiagudo de Broly (cuboides sobre la cabeza + melena trasera)
 *  - un aura verde translúcida con textura animada alrededor de todo el cuerpo
 */
public class HairFeatureRenderer extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
    public static final EntityModelLayer LAYER = new EntityModelLayer(Identifier.of(LegendarySSJ.MOD_ID, "ssj_hair"), "main");

    private static final Identifier HAIR_TEXTURE = Identifier.of(LegendarySSJ.MOD_ID, "textures/entity/ssj_hair.png");
    private static final Identifier SWIRL_TEXTURE = Identifier.ofVanilla("textures/entity/creeper/creeper_armor.png");
    private static final int FULL_BRIGHT = 0xF000F0;

    private final ModelPart hair;

    public HairFeatureRenderer(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context,
                               EntityModelLoader loader) {
        super(context);
        this.hair = loader.getModelPart(LAYER).getChild("hair");
    }

    public static TexturedModelData createModelData() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();

        // Gorro de pelo que cubre la parte alta de la cabeza
        ModelPartData hair = root.addChild("hair",
                ModelPartBuilder.create().uv(0, 0).cuboid(-4.6f, -9.2f, -4.6f, 9.2f, 4.5f, 9.2f),
                ModelTransform.NONE);

        ModelPartBuilder spike = ModelPartBuilder.create().uv(0, 16).cuboid(-1.5f, -11f, -1.5f, 3, 11, 3);
        ModelPartBuilder tall = ModelPartBuilder.create().uv(0, 16).cuboid(-1.5f, -14f, -1.5f, 3, 14, 3);

        // pivotX, pivotY, pivotZ, pitch, yaw, roll
        hair.addChild("s_center", tall, ModelTransform.of(0, -8.5f, 0, 0, 0, 0));
        hair.addChild("s_left", spike, ModelTransform.of(-2.5f, -8.5f, 0, 0, 0, -0.45f));
        hair.addChild("s_right", spike, ModelTransform.of(2.5f, -8.5f, 0, 0, 0, 0.45f));
        hair.addChild("s_back", spike, ModelTransform.of(0, -8.5f, 2.5f, -0.55f, 0, 0));
        hair.addChild("s_back_l", spike, ModelTransform.of(-2.5f, -8.5f, 2.5f, -0.5f, 0.3f, -0.35f));
        hair.addChild("s_back_r", spike, ModelTransform.of(2.5f, -8.5f, 2.5f, -0.5f, -0.3f, 0.35f));
        hair.addChild("s_bang", spike, ModelTransform.of(0, -8.2f, -3f, 0.75f, 0, 0));
        hair.addChild("s_side_l", spike, ModelTransform.of(-3.5f, -7f, -1f, 0, 0, -1.0f));
        hair.addChild("s_side_r", spike, ModelTransform.of(3.5f, -7f, -1f, 0, 0, 1.0f));

        // Melena larga que cae por la espalda
        hair.addChild("mane",
                ModelPartBuilder.create().uv(16, 16).cuboid(-3.5f, 0f, 0f, 7, 16, 2),
                ModelTransform.of(0, -8f, 4.2f, 0.12f, 0, 0));

        return TexturedModelData.of(data, 64, 64);
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                       AbstractClientPlayerEntity player, float limbAngle, float limbDistance, float tickDelta,
                       float animationProgress, float headYaw, float headPitch) {
        if (!ClientState.TRANSFORMED.contains(player.getUuid()) || player.isInvisible()) return;

        float age = player.age + tickDelta;

        // ---- aura envolvente (el mismo modelo, un poco más grande, con textura de energía animada)
        matrices.push();
        float s = 1.06f;
        matrices.translate(0, 1.5f * (1f - s), 0); // mantiene los pies en el suelo al escalar
        matrices.scale(s, s, s);
        float off = (age * 0.015f) % 1.0f;
        VertexConsumer aura = vertexConsumers.getBuffer(RenderLayer.getEnergySwirl(SWIRL_TEXTURE, off, off));
        this.getContextModel().render(matrices, aura, FULL_BRIGHT, OverlayTexture.DEFAULT_UV, 0xFF3CFF3C);
        matrices.pop();

        // ---- pelo
        hair.roll = (float) Math.sin(age * 0.25f) * 0.025f;
        hair.pitch = (float) Math.sin(age * 0.19f) * 0.02f;
        matrices.push();
        this.getContextModel().head.rotate(matrices);
        VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(HAIR_TEXTURE));
        hair.render(matrices, vc, FULL_BRIGHT, OverlayTexture.DEFAULT_UV);
        matrices.pop();
    }
}
