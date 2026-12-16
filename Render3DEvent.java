package com.glass.client.event.events;

import com.glass.client.event.Event;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;

public class Render3DEvent extends Event {
    public final MatrixStack matrices;
    public final VertexConsumerProvider consumers;
    public final float tickDelta;

    public Render3DEvent(MatrixStack matrices, float tickDelta) { this(matrices, null, tickDelta); }

    public Render3DEvent(MatrixStack matrices, VertexConsumerProvider consumers, float tickDelta) {
        this.matrices = matrices; this.consumers = consumers; this.tickDelta = tickDelta;
    }
}
