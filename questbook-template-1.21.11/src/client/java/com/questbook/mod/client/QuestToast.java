package com.questbook.mod.client;

import com.questbook.mod.quest.QuestNotification;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Notification shown at the top of the screen for five seconds when a quest is
 * completed.
 */
public final class QuestToast {

    private static final long DURATION_MILLIS = 5000L;

    private static QuestNotification current;
    private static long expiresAt = 0L;

    private QuestToast() {
    }

    public static void show(QuestNotification notification) {
        current = notification;
        expiresAt = System.currentTimeMillis() + DURATION_MILLIS;
    }

    public static void render(GuiGraphics graphics) {
        if (current == null || System.currentTimeMillis() > expiresAt) {
            return;
        }

        Minecraft client = Minecraft.getInstance();

        if (client.font == null || client.level == null) {
            return;
        }

        String title = "Misión completada: " + current.questTitle();
        String subtitle = current.hasUpgrade()
                ? "Mejora desbloqueada: " + current.upgradeTitle()
                : "";

        int screenWidth = graphics.guiWidth();

        int titleWidth = client.font.width(title);
        int subtitleWidth = subtitle.isEmpty() ? 0 : client.font.width(subtitle);

        int boxWidth = Math.max(titleWidth, subtitleWidth) + 24;
        int boxHeight = subtitle.isEmpty() ? 26 : 38;

        int left = (screenWidth - boxWidth) / 2;
        int top = 12;

        graphics.fill(left, top, left + boxWidth, top + boxHeight, 0xF0202020);
        graphics.fill(left, top, left + boxWidth, top + 2, 0xFF63D63F);

        graphics.drawString(
                client.font,
                title,
                left + 12,
                top + 7,
                0xFF63D63F,
                true
        );

        if (!subtitle.isEmpty()) {
            graphics.drawString(
                    client.font,
                    subtitle,
                    left + 12,
                    top + 19,
                    0xFFE6E6E6,
                    true
            );
        }
    }
}
