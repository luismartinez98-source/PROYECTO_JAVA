package com.questbook.mod.event;

import com.questbook.mod.QuestBook;
import com.questbook.mod.quest.ObjectiveType;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Connects Minecraft gameplay events with the quest system.
 */
public final class QuestEvents {

    private static final int INVENTORY_SCAN_INTERVAL = 20;
    private static final double WALK_STEP_LIMIT = 1.5D;

    private static final Map<UUID, double[]> LAST_POSITION = new HashMap<>();
    private static final Map<UUID, Boolean> LAST_ON_GROUND = new HashMap<>();

    /** Accumulates the walked distance without rounding it every tick. */
    private static final Map<UUID, Double> WALK_ACCUMULATOR = new HashMap<>();

    private static boolean registered = false;

    /** Guards the re-entrant call used to cap super jump fall damage. */
    private static final ThreadLocal<Boolean> REDUCING_FALL = ThreadLocal.withInitial(() -> false);

    private static int inventoryTimer = 0;

    private QuestEvents() {
    }

    public static void register() {
        if (registered) {
            return;
        }

        registered = true;

        // ---- Blocks broken ------------------------------------------------
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {

            String blockId = BuiltInRegistries.BLOCK
                    .getKey(state.getBlock())
                    .toString();

            QuestBook.QUEST_MANAGER.addProgress(ObjectiveType.BREAK_BLOCK, blockId, 1);
        });

        // ---- Entities killed ----------------------------------------------
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {

            if (!(damageSource.getEntity() instanceof ServerPlayer killer)) {
                return;
            }

            String entityId = BuiltInRegistries.ENTITY_TYPE
                    .getKey(entity.getType())
                    .toString();

            QuestBook.QUEST_MANAGER.addProgress(
                    ObjectiveType.KILL_ENTITY,
                    entityId,
                    1
            );
        });

        // ---- Damage dealt (bows) -------------------------------------------
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, taken, blocked) -> {

            if (!(source.getEntity() instanceof ServerPlayer shooter)) {
                return;
            }

            if (!(source.getDirectEntity() instanceof AbstractArrow)) {
                return;
            }

            String entityId = BuiltInRegistries.ENTITY_TYPE
                    .getKey(entity.getType())
                    .toString();

            QuestBook.QUEST_MANAGER.addProgress(
                    ObjectiveType.SHOOT_ENTITY,
                    entityId,
                    1
            );

            // Extra arrow damage granted by the "Flechas daño" upgrade.
            double bonus = 0.0D;

            for (var upgrade : QuestBook.QUEST_MANAGER.getUpgrades()) {
                if (upgrade.getArrowDamage() > 0.0D
                        && QuestBook.QUEST_MANAGER.isUpgradeActive(upgrade.getId())) {
                    bonus += upgrade.getArrowDamage();
                }
            }

            if (bonus > 0.0D && shooter.level() instanceof net.minecraft.server.level.ServerLevel level) {
                entity.hurtServer(level, shooter.damageSources().magic(), (float) bonus);
            }
        });

        // ---- Player tick: walking, jumping and inventory --------------------
        ServerTickEvents.END_SERVER_TICK.register(server -> {

            inventoryTimer++;

            boolean scanInventory = inventoryTimer >= INVENTORY_SCAN_INTERVAL;

            if (scanInventory) {
                inventoryTimer = 0;
            }

            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                trackMovement(player);
                UpgradeApplier.sync(player, QuestBook.QUEST_MANAGER);

                if (scanInventory) {
                    scanInventory(player);
                }
            }

            LaserBeam.tick(server.getPlayerList().getPlayers());
        });

        // ---- Fall damage is reduced for players with the jump upgrade ------
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayer player)) {
                return true;
            }

            if (!source.is(net.minecraft.world.damagesource.DamageTypes.FALL)) {
                return true;
            }

            if (!hasJumpUpgrade(player)) {
                return true;
            }

            if (REDUCING_FALL.get()) {
                return true;
            }

            // The super jump gives extra fall tolerance (2 hearts) instead of
            // ignoring the damage completely.
            float reduced = Math.max(0.0F, amount - 4.0F);

            if (reduced <= 0.0F) {
                return false;
            }

            reduced = Math.min(reduced, 14.0F);

            REDUCING_FALL.set(true);

            try {
                player.hurtServer(
                        (net.minecraft.server.level.ServerLevel) player.level(),
                        source,
                        reduced
                );
            } finally {
                REDUCING_FALL.set(false);
            }

            return false;
        });

        // ---- Player join: re-apply upgrades --------------------------------
        ServerPlayerEvents.JOIN.register(player -> {
            UpgradeApplier.applyAll(
                    player,
                    QuestBook.QUEST_MANAGER
            );

            LAST_POSITION.put(player.getUUID(), positionOf(player));
            LAST_ON_GROUND.put(player.getUUID(), player.onGround());
        });

        // ---- Respawn: the player entity is new, apply the upgrades again ----
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            UpgradeApplier.forget(newPlayer);
            UpgradeApplier.applyAll(newPlayer, QuestBook.QUEST_MANAGER);

            LAST_POSITION.put(newPlayer.getUUID(), positionOf(newPlayer));
            LAST_ON_GROUND.put(newPlayer.getUUID(), newPlayer.onGround());
        });

        ServerPlayerEvents.LEAVE.register(player -> {
            LAST_POSITION.remove(player.getUUID());
            LAST_ON_GROUND.remove(player.getUUID());
            WALK_ACCUMULATOR.remove(player.getUUID());
            UpgradeApplier.forget(player);
            LaserBeam.stop(player);
        });
    }

    private static boolean hasJumpUpgrade(ServerPlayer player) {
        for (var upgrade : QuestBook.QUEST_MANAGER.getUpgrades()) {
            if (upgrade.getJumpMultiplier() > 0.0D
                    && QuestBook.QUEST_MANAGER.isUpgradeActive(upgrade.getId())) {
                return true;
            }
        }

        return false;
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static void trackMovement(ServerPlayer player) {
        double[] previous = LAST_POSITION.put(player.getUUID(), positionOf(player));

        if (previous != null) {
            double dx = player.getX() - previous[0];
            double dz = player.getZ() - previous[2];
            double distance = Math.sqrt(dx * dx + dz * dz);

            if (distance > 0.01D && distance < WALK_STEP_LIMIT) {
                double accumulated = WALK_ACCUMULATOR.getOrDefault(player.getUUID(), 0.0D)
                        + distance;

                int whole = (int) accumulated;

                if (whole > 0) {
                    QuestBook.QUEST_MANAGER.addProgress(
                            ObjectiveType.TRAVEL_DISTANCE,
                            "minecraft:overworld",
                            whole
                    );

                    accumulated -= whole;
                }

                WALK_ACCUMULATOR.put(player.getUUID(), accumulated);
            }
        }

        boolean onGround = player.onGround();
        Boolean wasOnGround = LAST_ON_GROUND.put(player.getUUID(), onGround);

        if (Boolean.TRUE.equals(wasOnGround) && !onGround && player.getDeltaMovement().y > 0.0D) {
            QuestBook.QUEST_MANAGER.addProgress(ObjectiveType.JUMP, "minecraft:player", 1);
        }
    }

    private static double[] positionOf(ServerPlayer player) {
        return new double[]{player.getX(), player.getY(), player.getZ()};
    }

    private static void scanInventory(ServerPlayer player) {
        Map<String, Integer> totals = new HashMap<>();

        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.isEmpty()) {
                continue;
            }

            String itemId = BuiltInRegistries.ITEM
                    .getKey(stack.getItem())
                    .toString();

            totals.merge(itemId, stack.getCount(), Integer::sum);
        }

        totals.forEach((itemId, count) ->
                QuestBook.QUEST_MANAGER.setProgress(
                        ObjectiveType.COLLECT_ITEM,
                        itemId,
                        count
                )
        );
    }
}
