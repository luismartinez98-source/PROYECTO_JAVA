package com.questbook.mod.client.mixin;

import com.questbook.mod.client.LaserClient;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cinematic camera used by the "Proyectarse" ability: while the beam is active
 * the camera orbits the player at different distances and angles.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    public abstract Vec3 position();

    @Inject(method = "setup", at = @At("TAIL"))
    private void questbook$cinematicBeam(
            Level level,
            Entity cameraEntity,
            boolean detached,
            boolean thirdPerson,
            float partialTick,
            CallbackInfo callbackInfo
    ) {
        if (!LaserClient.isFiring()) {
            return;
        }

        float time = LaserClient.elapsedSeconds();

        // Orbit around the player, always looking at them.
        double angle = time * 0.75D + Math.PI * 0.35D;
        double radius = 3.2D + 1.2D * Math.sin(time * 0.7D);
        double height = 0.9D + 0.6D * Math.sin(time * 0.5D + 0.7D);

        Vec3 eye = cameraEntity.getEyePosition();
        Vec3 target = cameraEntity.position().add(
                0.0D,
                cameraEntity.getEyeHeight() * 0.7D,
                0.0D
        );

        Vec3 cameraPosition = eye.add(
                Math.cos(angle) * radius,
                height,
                Math.sin(angle) * radius
        );

        Vec3 direction = target.subtract(cameraPosition).normalize();

        float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
        float pitch = (float) -Math.toDegrees(Math.asin(direction.y));

        setPosition(cameraPosition);
        setRotation(yaw, pitch);
    }
}
