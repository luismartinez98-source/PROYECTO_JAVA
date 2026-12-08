package com.questbook.mod.event;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The "Proyectarse" beam: a red energy ray that travels 100 blocks, sets the
 * first entity it touches on fire and leaves fire where it lands.
 *
 * <p>The visual is a cone of dust particles: every ray starts at the player's
 * eyes and spreads out the further it travels, so the beam looks narrow at the
 * origin and wide at the end.</p>
 */
public final class CyclopsRay {

    public static final double RANGE = 100.0D;

    private static final float DAMAGE = 4.0F;
    private static final int FIRE_SECONDS = 6;
    private static final int RED = 0xFF2A00;

    private static final int CONE_RAYS = 4;
    private static final double CONE_SPACING = 1.3D;
    private static final double CONE_MAX_RADIUS = 1.25D;

    private static final Map<BlockPos, Integer> BURN_STAGES = new HashMap<>();

    private CyclopsRay() {
    }

    // ------------------------------------------------------------------
    // Geometry
    // ------------------------------------------------------------------

    public static Vec3[] beamEnds(ServerPlayer player) {
        Vec3 start = player.position().add(
                0.0D,
                player.getEyeHeight(net.minecraft.world.entity.Pose.STANDING) + 0.10D,
                0.0D
        );
        Vec3 direction = player.getLookAngle();
        Vec3 end = start.add(direction.scale(RANGE));

        HitResult blockHit = player.pick(RANGE, 1.0F, false);

        if (blockHit.getType() == HitResult.Type.BLOCK) {
            end = blockHit.getLocation();
        }

        return new Vec3[]{start, end};
    }

    // ------------------------------------------------------------------
    // Visuals
    // ------------------------------------------------------------------

    /**
     * Draws the beam for one tick.
     *
     * <p>It is built as four colour layers that share the same origin and open
     * into a cone: a white hot core, a yellow layer, an orange layer and a red
     * edge. The points are packed close to the player and spaced out with the
     * distance, so the ray reads as a solid straight line without flooding the
     * server with particles.</p>
     */
    /**
     * Only a handful of sparks are spawned here: the beam itself is drawn as
     * real geometry on the client (see LaserBeamRenderer).
     */
    public static void drawBeam(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3[] ends = beamEnds(player);
        Vec3 start = ends[0];
        Vec3 end = ends[1];

        // Sparks where the beam hits.
        level.sendParticles(
                new DustParticleOptions(0xFFFF6600, 1.3F),
                end.x,
                end.y,
                end.z,
                10,
                0.35D,
                0.35D,
                0.35D,
                0.04D
        );

        // Halo around the face at eye level: white, amber and orange.
        Vec3 look = player.getLookAngle();

        Vec3 reference = Math.abs(look.y) > 0.99D
                ? new Vec3(1.0D, 0.0D, 0.0D)
                : new Vec3(0.0D, 1.0D, 0.0D);

        Vec3 right = look.cross(reference).normalize();
        Vec3 up = right.cross(look).normalize();

        for (int index = 0; index < 16; index++) {
            double angle = Math.toRadians(-20.0D + (220.0D / 15.0D) * index);
            double radius = 0.30D + level.random.nextDouble() * 0.10D;

            Vec3 point = start
                    .add(right.scale(Math.cos(angle) * radius))
                    .add(up.scale(Math.sin(angle) * radius));

            int color = index % 3 == 0
                    ? 0xFFFFFFFF
                    : (index % 3 == 1 ? 0xFFFFC04A : 0xFFFF6600);

            level.sendParticles(
                    new DustParticleOptions(color, 0.70F),
                    point.x,
                    point.y,
                    point.z,
                    1,
                    0.02D,
                    0.02D,
                    0.02D,
                    0.0D
            );
        }

        // Particles in front of the eyes, so they hide them instead of sitting
        // inside the head.
        Vec3 glow = start.add(player.getLookAngle().scale(0.32D));

        for (int index = 0; index < 40; index++) {
            double radius = 0.18D * Math.sqrt(level.random.nextDouble());
            double theta = level.random.nextDouble() * Math.PI * 2.0D;
            double phi = Math.acos(2.0D * level.random.nextDouble() - 1.0D);

            double dx = radius * Math.sin(phi) * Math.cos(theta);
            double dy = radius * Math.cos(phi) * 0.8D;
            double dz = radius * Math.sin(phi) * Math.sin(theta);

            int color = index % 3 == 0
                    ? 0xFFFFFFFF
                    : (index % 3 == 1 ? 0xFFFFC04A : 0xFFFF6600);

            level.sendParticles(
                    new DustParticleOptions(color, 0.85F),
                    glow.x + dx,
                    glow.y + dy,
                    glow.z + dz,
                    1,
                    0.0D,
                    0.0D,
                    0.0D,
                    0.0D
            );
        }

        // Extra sparks right where the beam is born.
        for (int index = 0; index < 6; index++) {
            level.sendParticles(
                    new DustParticleOptions(0xFFFFFFFF, 1.1F),
                    start.x,
                    start.y,
                    start.z,
                    1,
                    0.14D,
                    0.14D,
                    0.14D,
                    0.02D
            );
        }
    }

    // ------------------------------------------------------------------
    // Damage
    // ------------------------------------------------------------------

    /**
     * Applies the beam damage for one strike: ignites and hurts the first
     * entity in the path, or sets fire to the block it hits.
     */
    public static void strike(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3[] ends = beamEnds(player);
        Vec3 start = ends[0];
        Vec3 end = ends[1];

        Entity target = findTarget(level, player, start, end);

        if (target != null) {
            target.igniteForSeconds(FIRE_SECONDS);
            target.hurtServer(level, level.damageSources().magic(), DAMAGE);

            // The beam pushes the target away from the player.
            Vec3 push = player.getLookAngle().normalize();

            target.push(push.x * 1.9D, 0.35D, push.z * 1.9D);
            target.hurtMarked = true;

            level.sendParticles(
                    new DustParticleOptions(0xFF6600, 0.9F),
                    target.getX(),
                    target.getY() + 0.8D,
                    target.getZ(),
                    12,
                    0.4D,
                    0.4D,
                    0.4D,
                    0.05D
            );

            return;
        }

        HitResult blockHit = player.pick(RANGE, 1.0F, false);

        if (blockHit instanceof BlockHitResult hit) {
            scorch(level, hit.getBlockPos());
        }
    }

    public static void playStartSound(ServerPlayer player) {
        player.level().playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.WARDEN_SONIC_BOOM,
                SoundSource.PLAYERS,
                1.4F,
                0.55F
        );
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static Entity findTarget(ServerLevel level, ServerPlayer player, Vec3 start, Vec3 end) {
        AABB search = new AABB(start, end).inflate(1.0D);

        List<Entity> candidates = level.getEntities(player, search);

        Entity closest = null;
        double closestDistance = Double.MAX_VALUE;

        for (Entity candidate : candidates) {
            if (!candidate.isPickable() || candidate.isSpectator()) {
                continue;
            }

            Optional<Vec3> intersection = candidate
                    .getBoundingBox()
                    .inflate(candidate.getPickRadius())
                    .clip(start, end);

            if (intersection.isEmpty()) {
                continue;
            }

            double distance = start.distanceTo(intersection.get());

            if (distance < closestDistance) {
                closestDistance = distance;
                closest = candidate;
            }
        }

        return closest;
    }

    /**
     * Burns the area around the impact point.
     *
     * <p>Blocks are converted in stages based on how close they are to the
     * centre: the outer ring turns into ash, the middle ring into charcoal and
     * the innermost blocks into magma, until the block being hit is destroyed
     * by the raw power of the beam.</p>
     */
    /**
     * Burns the surface around the impact point, from any angle.
     *
     * <p>Only blocks that are exposed to air are converted, so the damage is
     * always visible on the face the player is shooting, and the nearest blocks
     * are processed first.</p>
     */
    private static void scorch(ServerLevel level, BlockPos center) {
        record Target(BlockPos pos, double distance) {
        }

        List<Target> targets = new ArrayList<>();

        for (BlockPos candidate : BlockPos.betweenClosed(
                center.offset(-4, -3, -4),
                center.offset(4, 3, 4)
        )) {
            BlockPos pos = candidate.immutable();
            var state = level.getBlockState(pos);

            if (state.isAir() || !state.getFluidState().isEmpty()) {
                continue;
            }

            // Fire is already fire: never turn it into ash.
            if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)
                    || state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)) {
                continue;
            }

            // Only exposed blocks, so the beam always burns the visible face.
            if (!isExposed(level, pos)) {
                continue;
            }

            double distance = Math.sqrt(
                    pos.distToCenterSqr(
                            center.getX() + 0.5D,
                            center.getY() + 0.5D,
                            center.getZ() + 0.5D
                    )
            );

            if (distance > 4.0D) {
                continue;
            }

            targets.add(new Target(pos, distance));
        }

        targets.sort(Comparator.comparingDouble(Target::distance));

        int changed = 0;

        for (Target target : targets) {
            if (changed >= 16) {
                break;
            }

            BlockPos pos = target.pos();
            double distance = target.distance();
            int heat = BURN_STAGES.merge(pos, 1, Integer::sum);

            if (distance < 1.4D) {
                // Point blank: melt, then obliterate.
                if (heat >= 4) {
                    level.removeBlock(pos, false);
                    BURN_STAGES.remove(pos);
                } else {
                    level.setBlockAndUpdate(pos, Blocks.MAGMA_BLOCK.defaultBlockState());
                }
            } else if (distance < 2.6D) {
                // Close: charred blocks.
                if (heat >= 6) {
                    level.setBlockAndUpdate(pos, Blocks.MAGMA_BLOCK.defaultBlockState());
                } else {
                    level.setBlockAndUpdate(pos, Blocks.COAL_BLOCK.defaultBlockState());
                }
            } else {
                // Outer ring: ash.
                level.setBlockAndUpdate(pos, Blocks.GRAY_CONCRETE_POWDER.defaultBlockState());
            }

            changed++;
        }

        // Keep the fire on top of the impact.
        BlockPos above = center.above();

        if (level.isEmptyBlock(above)) {
            level.setBlockAndUpdate(above, Blocks.FIRE.defaultBlockState());
        }
    }

    private static boolean isExposed(ServerLevel level, BlockPos pos) {
        for (var direction : net.minecraft.core.Direction.values()) {
            if (level.getBlockState(pos.relative(direction)).isAir()) {
                return true;
            }
        }

        return false;
    }
}
