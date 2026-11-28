package com.example.hell_yeah_stuff.client;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.entity.GrappleBoltEntity;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Рендер самого болта (обычная стрела со своей текстурой).
 *
 * Верёвка НЕ рисуется здесь: рендер сущности не вызывается за фрустумом
 * камеры, а внутри Sable-плота идёт с матрицей позы саб-левела (мировые
 * вектора верёвки искажались бы — трос «худел» и уезжал от игрока).
 * Трос рисует {@link GrappleRopeRenderer} отдельным мировым проходом
 * (RenderLevelStageEvent).
 */
public class GrappleBoltRenderer extends ArrowRenderer<GrappleBoltEntity> {

    public static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "textures/entity/projectiles/grapple_bolt.png");

    public GrappleBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(GrappleBoltEntity entity) {
        return TEXTURE;
    }
}
