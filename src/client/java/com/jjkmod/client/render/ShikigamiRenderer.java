package com.jjkmod.client.render;

import com.jjkmod.JJKMod;
import com.jjkmod.entities.ShikigamiEntity;
import com.jjkmod.entities.ShikigamiKind;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.ChickenModel;
import net.minecraft.client.model.CowModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Usa modelos de animales de Minecraft como base, con texturas propias, hasta tener modelos propios. */
public class ShikigamiRenderer extends MobRenderer<ShikigamiEntity, EntityModel<ShikigamiEntity>> {
    private final ShikigamiKind kind;

    public ShikigamiRenderer(EntityRendererProvider.Context context, ShikigamiKind kind) {
        super(context, model(context, kind), 0.4f * kind.scale());
        this.kind = kind;
    }

    private static EntityModel<ShikigamiEntity> model(EntityRendererProvider.Context context, ShikigamiKind kind) {
        return switch (kind) {
            case NUE -> new ChickenModel<>(context.bakeLayer(ModelLayers.CHICKEN));
            case ELEPHANT -> new CowModel<>(context.bakeLayer(ModelLayers.COW));
            default -> new QuadrupedModel<>(context.bakeLayer(ModelLayers.PIG));
        };
    }

    @Override
    protected void scale(ShikigamiEntity entity, PoseStack pose, float partialTick) {
        pose.scale(kind.scale(), kind.scale(), kind.scale());
    }

    @Override
    public ResourceLocation getTextureLocation(ShikigamiEntity entity) {
        String name = kind == ShikigamiKind.DOG ? (entity.getId() % 2 == 0 ? "shikigami_dog_white" : "shikigami_dog_black")
                : kind.id();
        return JJKMod.id("textures/entity/" + name + ".png");
    }
}
