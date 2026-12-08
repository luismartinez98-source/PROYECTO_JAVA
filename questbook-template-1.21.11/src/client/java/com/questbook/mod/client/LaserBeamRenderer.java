package com.questbook.mod.client;

import com.questbook.mod.event.CyclopsRay;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the "Proyectarse" beam as real geometry.
 *
 * <p>The beam is a rectangular tube: four faces (top, bottom, left and right)
 * stacked in three colour layers, so it reads as a solid laser from every
 * angle instead of a flat sheet.</p>
 */
public final class LaserBeamRenderer {

    private static final int SEGMENTS = 18;

    /** Identity pose: the vertices are already relative to the camera. */
    private static final PoseStack IDENTITY = new PoseStack();

    private LaserBeamRenderer() {
    }

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(LaserBeamRenderer::render);
    }

    private static void render(WorldRenderContext context) {
        Minecraft client = Minecraft.getInstance();

        if (!LaserClient.isFiring() || client.player == null || client.level == null) {
            return;
        }

        // Standing eye height: the player crouches while firing, so using the
        // current eye height would place the beam too low.
        Vec3 start = client.player.position().add(
                0.0D,
                client.player.getEyeHeight(Pose.STANDING) + 0.10D,
                0.0D
        );

        double range = CyclopsRay.RANGE;
        Vec3 end = start.add(client.player.getLookAngle().scale(range));

        HitResult hit = client.player.pick(range, 1.0F, false);

        if (hit.getType() == HitResult.Type.BLOCK) {
            end = hit.getLocation();
        }

        Vec3 camera = client.gameRenderer.getMainCamera().position();

        // Vertex coordinates must be relative to the camera.
        Vec3 startPoint = start.subtract(camera);
        Vec3 endPoint = end.subtract(camera);

        context.commandQueue().submitCustomGeometry(
                IDENTITY,
                RenderTypes.lightning(),
                (pose, consumer) -> draw(consumer, pose, startPoint, endPoint)
        );
    }

    private static void draw(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            Vec3 start,
            Vec3 end
    ) {
        Vec3 delta = end.subtract(start);
        double length = delta.length();

        if (length < 0.01D) {
            return;
        }

        Vec3 direction = delta.scale(1.0D / length);

        Vec3 reference = Math.abs(direction.y) > 0.99D
                ? new Vec3(1.0D, 0.0D, 0.0D)
                : new Vec3(0.0D, 1.0D, 0.0D);

        Vec3 right = direction.cross(reference).normalize();
        Vec3 up = right.cross(direction).normalize();

        Vec3 origin = start.add(direction.scale(0.08D));

        // Three nested boxes: white core, yellow body, orange glow.
        // halfWidth is horizontal, halfHeight is vertical (taller than wide).
        box(consumer, pose, origin, direction, right, up, length,
                0.05D, 0.060D, 255, 255, 255, 205);

        box(consumer, pose, origin, direction, right, up, length,
                0.14D, 0.150D, 255, 242, 160, 140);

        box(consumer, pose, origin, direction, right, up, length,
                0.30D, 0.340D, 255, 130, 20, 85);
    }

    /**
     * Draws a rectangular tube: top, bottom, left and right faces.
     */
    private static void box(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            Vec3 start,
            Vec3 direction,
            Vec3 right,
            Vec3 up,
            double length,
            double halfWidth,
            double halfHeight,
            int red,
            int green,
            int blue,
            int alpha
    ) {
        // Top and bottom faces (big): horizontal quads.
        face(consumer, pose, start, direction, up.scale(halfHeight), right, halfWidth,
                length, red, green, blue, alpha);

        face(consumer, pose, start, direction, up.scale(-halfHeight), right, halfWidth,
                length, red, green, blue, alpha);

        // Left and right faces (medium): vertical quads.
        face(consumer, pose, start, direction, right.scale(halfWidth), up, halfHeight,
                length, red, green, blue, alpha);

        face(consumer, pose, start, direction, right.scale(-halfWidth), up, halfHeight,
                length, red, green, blue, alpha);
    }

    /**
     * One face of the tube, emitted double sided so it never disappears.
     */
    private static void face(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            Vec3 start,
            Vec3 direction,
            Vec3 offset,
            Vec3 span,
            double halfSpan,
            double length,
            int red,
            int green,
            int blue,
            int alpha
    ) {
        for (int index = 0; index < SEGMENTS; index++) {
            double t0 = (double) index / SEGMENTS;
            double t1 = (double) (index + 1) / SEGMENTS;

            // The beam opens slightly towards the end.
            double grow0 = 0.55D + 1.25D * t0;
            double grow1 = 0.55D + 1.25D * t1;

            Vec3 c0 = start.add(direction.scale(length * t0)).add(offset);
            Vec3 c1 = start.add(direction.scale(length * t1)).add(offset);

            Vec3 a0 = c0.add(span.scale(halfSpan * grow0));
            Vec3 b0 = c0.subtract(span.scale(halfSpan * grow0));
            Vec3 a1 = c1.add(span.scale(halfSpan * grow1));
            Vec3 b1 = c1.subtract(span.scale(halfSpan * grow1));

            int segmentAlpha = (int) (alpha * (1.0D - 0.20D * t1));

            // Front side.
            vertex(consumer, pose, a0, red, green, blue, segmentAlpha);
            vertex(consumer, pose, b0, red, green, blue, segmentAlpha);
            vertex(consumer, pose, b1, red, green, blue, segmentAlpha);

            vertex(consumer, pose, b1, red, green, blue, segmentAlpha);
            vertex(consumer, pose, a1, red, green, blue, segmentAlpha);
            vertex(consumer, pose, a0, red, green, blue, segmentAlpha);

            // Back side.
            vertex(consumer, pose, a0, red, green, blue, segmentAlpha);
            vertex(consumer, pose, b1, red, green, blue, segmentAlpha);
            vertex(consumer, pose, b0, red, green, blue, segmentAlpha);

            vertex(consumer, pose, a0, red, green, blue, segmentAlpha);
            vertex(consumer, pose, a1, red, green, blue, segmentAlpha);
            vertex(consumer, pose, b1, red, green, blue, segmentAlpha);
        }
    }

    private static void vertex(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            Vec3 point,
            int red,
            int green,
            int blue,
            int alpha
    ) {
        consumer.addVertex(pose, (float) point.x, (float) point.y, (float) point.z)
                .setColor(red, green, blue, alpha);
    }
}
