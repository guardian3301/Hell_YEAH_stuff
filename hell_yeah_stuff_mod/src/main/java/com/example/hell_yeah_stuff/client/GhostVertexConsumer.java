package com.example.hell_yeah_stuff.client;

import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * Обёртка вершин призрака: делегирует всё родительскому потребителю и
 * умножает альфу вершин на {@code alpha}.
 *
 * <p>Работает только с render type, уважающими альфу вершин
 * ({@code entityTranslucent}, {@code itemEntityTranslucentCull}); cutout-тайпы
 * используют бинарный порог — для них рендер-тайп нужно менять отдельно.
 */
public class GhostVertexConsumer implements VertexConsumer {

    private final VertexConsumer parent;
    private final float alpha;

    public GhostVertexConsumer(VertexConsumer parent, float alpha) {
        this.parent = parent;
        this.alpha = alpha;
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        parent.setColor(r, g, b, Math.max(0, (int) (a * alpha)));
        return this;
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        parent.addVertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        parent.setUv(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        parent.setUv1(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        parent.setUv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        parent.setNormal(x, y, z);
        return this;
    }
}
