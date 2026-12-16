package com.glass.client.render;

import com.glass.client.event.events.Render3DEvent;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** Draws world-space wireframe boxes (thin boxes double as lines and dots). */
public final class Render3DUtil {
    private Render3DUtil() {}

    public static void boxes(Render3DEvent e, List<Box> boxes, int argb) {
        if (boxes.isEmpty() || e.matrices == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        VertexConsumerProvider provider = e.consumers;
        VertexConsumerProvider.Immediate own = null;
        if (provider == null) {
            own = mc.getBufferBuilders().getEntityVertexConsumers();
            provider = own;
        }
        float a = ((argb >>> 24) & 0xFF) / 255f, r = ((argb >> 16) & 0xFF) / 255f,
              g = ((argb >> 8) & 0xFF) / 255f, b = (argb & 0xFF) / 255f;
        Vec3d cam = mc.gameRenderer.getCamera().getPos();
        MatrixStack m = e.matrices;
        m.push();
        m.translate(-cam.x, -cam.y, -cam.z);
        VertexConsumer vc = provider.getBuffer(RenderLayer.getLines());
        for (Box box : boxes) VertexRendering.drawBox(m, vc, box, r, g, b, a);
        m.pop();
        if (own != null) own.draw(RenderLayer.getLines());
    }

    /** Projects a world position to scaled GUI coordinates, or null if behind the camera. */
    public static float[] project(Vec3d world) {
        MinecraftClient mc = MinecraftClient.getInstance();
        var cam = mc.gameRenderer.getCamera();
        Vec3d d = world.subtract(cam.getPos());
        double yaw = Math.toRadians(cam.getYaw()), pitch = Math.toRadians(cam.getPitch());
        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw), ry = 0, rz = -Math.sin(yaw);
        double ux = ry * fz - rz * fy, uy = rz * fx - rx * fz, uz = rx * fy - ry * fx;
        double z = d.x * fx + d.y * fy + d.z * fz;
        if (z < 0.05) return null;
        double x = d.x * rx + d.y * ry + d.z * rz;
        double y = d.x * ux + d.y * uy + d.z * uz;
        double fov = Math.toRadians(mc.options.getFov().getValue());
        int w = mc.getWindow().getScaledWidth(), h = mc.getWindow().getScaledHeight();
        double scale = (h / 2.0) / Math.tan(fov / 2.0);
        return new float[]{(float) (w / 2.0 + x / z * scale), (float) (h / 2.0 - y / z * scale)};
    }
}
