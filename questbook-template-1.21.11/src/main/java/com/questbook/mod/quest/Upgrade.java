package com.questbook.mod.quest;

import java.util.ArrayList;
import java.util.List;

/**
 * A permanent improvement unlocked by completing a quest. Upgrades that share
 * the same {@link #getGroup() group} are mutually exclusive (radio button
 * behaviour): only one of them can be active.
 */
public class Upgrade {

    private final String id;
    private final String title;
    private final String group;

    private final double health;
    private final double damage;
    private final double arrowDamage;
    private final double jumpMultiplier;
    private final double speedMultiplier;

    public Upgrade(
            String id,
            String title,
            String group,
            double health,
            double damage,
            double arrowDamage,
            double jumpMultiplier,
            double speedMultiplier
    ) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Upgrade ID cannot be empty.");
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Upgrade title cannot be empty.");
        }

        this.id = id;
        this.title = title;
        this.group = (group == null || group.isBlank()) ? id : group;
        this.health = health;
        this.damage = damage;
        this.arrowDamage = arrowDamage;
        this.jumpMultiplier = jumpMultiplier;
        this.speedMultiplier = speedMultiplier;
    }

    public boolean hasEffects() {
        return health != 0.0D
                || damage != 0.0D
                || arrowDamage != 0.0D
                || jumpMultiplier != 0.0D
                || speedMultiplier != 0.0D;
    }

    /**
     * Small text shown under the upgrade title, for example
     * "salud +2  daño +2" or "daño flecha +3".
     */
    public String getSubtitle() {
        List<String> parts = new ArrayList<>();

        if (health != 0.0D) {
            parts.add("salud +" + format(health));
        }
        if (damage != 0.0D) {
            parts.add("daño +" + format(damage));
        }
        if (arrowDamage != 0.0D) {
            parts.add("daño flecha +" + format(arrowDamage));
        }
        if (jumpMultiplier != 0.0D) {
            parts.add("salto x" + format(jumpMultiplier));
        }
        if (speedMultiplier != 0.0D) {
            parts.add("velocidad +" + format(speedMultiplier * 100.0D) + "%");
        }

        return String.join("  ", parts);
    }

    private static String format(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getGroup() {
        return group;
    }

    public double getHealth() {
        return health;
    }

    public double getDamage() {
        return damage;
    }

    public double getArrowDamage() {
        return arrowDamage;
    }

    public double getJumpMultiplier() {
        return jumpMultiplier;
    }

    public double getSpeedMultiplier() {
        return speedMultiplier;
    }
}
