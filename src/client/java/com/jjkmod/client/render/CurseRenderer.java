package com.jjkmod.client.render;

import com.jjkmod.JJKMod;
import com.jjkmod.entities.CurseEntity;
import com.jjkmod.entities.CurseGrade;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Maldiciones con cuerpo humanoide, textura y tamaño según su grado. */
public class CurseRenderer extends HumanoidMobRenderer<CurseEntity, HumanoidModel<CurseEntity>> {
    private final CurseGrade grade;
    private final ResourceLocation texture;

    public CurseRenderer(EntityRendererProvider.Context context, CurseGrade grade) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.5f * grade.scale());
        this.grade = grade;
        this.texture = JJKMod.id("textures/entity/" + grade.id() + ".png");
    }

    @Override
    protected void scale(CurseEntity entity, PoseStack pose, float partialTick) {
        pose.scale(grade.scale(), grade.scale(), grade.scale());
    }

    @Override
    public ResourceLocation getTextureLocation(CurseEntity entity) {
        return texture;
    }
}
