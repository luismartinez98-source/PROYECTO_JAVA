package com.questbook.mod.event;

import com.questbook.mod.quest.QuestManager;
import com.questbook.mod.quest.Upgrade;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.Holder;

/**
 * Applies the numeric effects of the active upgrades to a player.
 *
 * <p>Every effect is a transient attribute modifier with a stable identifier,
 * so it can be added and removed safely as often as needed.</p>
 */
public final class UpgradeApplier {

    private static final java.util.Map<java.util.UUID, String> LAST_SIGNATURE =
            new java.util.HashMap<>();

    private UpgradeApplier() {
    }

    /**
     * Re-applies the attribute modifiers only when the set of active upgrades
     * changed for this player. Cheap enough to call every server tick.
     */
    public static void sync(ServerPlayer player, QuestManager manager) {
        StringBuilder signature = new StringBuilder();

        for (Upgrade upgrade : manager.getUpgrades()) {
            if (manager.isUpgradeActive(upgrade.getId())) {
                signature.append(upgrade.getId()).append(',');
            }
        }

        String value = signature.toString();

        if (value.equals(LAST_SIGNATURE.get(player.getUUID()))) {
            return;
        }

        LAST_SIGNATURE.put(player.getUUID(), value);
        applyAll(player, manager);
    }

    public static void forget(ServerPlayer player) {
        LAST_SIGNATURE.remove(player.getUUID());
    }

    public static void applyAll(ServerPlayer player, QuestManager manager) {
        for (Upgrade upgrade : manager.getUpgrades()) {
            apply(player, upgrade, manager.isUpgradeActive(upgrade.getId()));
        }
    }

    public static void apply(ServerPlayer player, Upgrade upgrade, boolean active) {
        // Health is written in hearts in the properties, 1 heart = 2 health points.
        setModifier(
                player,
                Attributes.MAX_HEALTH,
                modifierId(upgrade, "health"),
                active ? upgrade.getHealth() * 2.0D : 0.0D,
                AttributeModifier.Operation.ADD_VALUE
        );

        setModifier(
                player,
                Attributes.ATTACK_DAMAGE,
                modifierId(upgrade, "damage"),
                active ? upgrade.getDamage() : 0.0D,
                AttributeModifier.Operation.ADD_VALUE
        );

        setModifier(
                player,
                Attributes.JUMP_STRENGTH,
                modifierId(upgrade, "jump"),
                active ? Math.max(0.0D, upgrade.getJumpMultiplier() - 1.0D) : 0.0D,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE
        );

        setModifier(
                player,
                Attributes.MOVEMENT_SPEED,
                modifierId(upgrade, "speed"),
                active ? upgrade.getSpeedMultiplier() : 0.0D,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE
        );

        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void setModifier(
            ServerPlayer player,
            Holder<Attribute> attribute,
            Identifier id,
            double amount,
            AttributeModifier.Operation operation
    ) {
        AttributeInstance instance = player.getAttribute(attribute);

        if (instance == null) {
            return;
        }

        instance.removeModifier(id);

        if (amount != 0.0D) {
            instance.addTransientModifier(new AttributeModifier(id, amount, operation));
        }
    }

    private static Identifier modifierId(Upgrade upgrade, String suffix) {
        return Identifier.fromNamespaceAndPath(
                "questbook",
                "upgrade_" + upgrade.getId() + "_" + suffix
        );
    }
}
