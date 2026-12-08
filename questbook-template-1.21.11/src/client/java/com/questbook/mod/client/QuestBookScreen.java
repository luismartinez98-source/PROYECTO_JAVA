package com.questbook.mod.client;

import com.questbook.mod.QuestBook;
import com.questbook.mod.event.UpgradeApplier;
import com.questbook.mod.quest.Quest;
import com.questbook.mod.quest.QuestManager;
import com.questbook.mod.quest.QuestProgress;
import com.questbook.mod.quest.Upgrade;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * The book interface: two tabs ("Objetivos" and "Mejoras") drawn with the
 * vanilla renderer so no custom textures are required.
 */
public class QuestBookScreen extends Screen {

    private static final int TAB_OBJECTIVES = 0;
    private static final int TAB_UPGRADES = 1;

    private static final int PANEL_WIDTH = 280;
    private static final int PANEL_HEIGHT = 210;
    private static final int TAB_WIDTH = 130;
    private static final int TAB_HEIGHT = 24;

    private static final int PADDING = 10;
    private static final int QUEST_ROW = 28;
    private static final int UPGRADE_ROW = 36;

    private static final int COLOR_PANEL = 0xFF3B3B3B;
    private static final int COLOR_BORDER = 0xFF8A8A8A;
    private static final int COLOR_TAB_ACTIVE = 0xFF3B3B3B;
    private static final int COLOR_TAB_INACTIVE = 0xFF1E1E1E;
    private static final int COLOR_ROW_ACTIVE = 0xFF4A4A4A;
    private static final int COLOR_ROW_LOCKED = 0xFF2E2E2E;
    private static final int COLOR_ROW_COMPLETED = 0xFF6FBF44;
    private static final int COLOR_SCROLL_TRACK = 0xFF202020;
    private static final int COLOR_SCROLL_THUMB = 0xFFB0B0B0;

    private int panelLeft;
    private int panelTop;

    private int selectedTab = TAB_OBJECTIVES;

    private int objectivesScroll = 0;
    private int upgradesScroll = 0;

    private boolean draggingVolume = false;

    public QuestBookScreen() {
        super(Component.literal("The adventurer's book"));
    }

    @Override
    protected void init() {
        this.panelLeft = (this.width - PANEL_WIDTH) / 2;
        this.panelTop = (this.height - PANEL_HEIGHT) / 2 + 10;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int contentTop() {
        return panelTop + PADDING;
    }

    private int contentBottom() {
        return panelTop + PANEL_HEIGHT - PADDING;
    }

    private int contentHeight() {
        return contentBottom() - contentTop();
    }

    // ------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderTransparentBackground(graphics);

        drawTabs(graphics);

        graphics.fill(
                panelLeft, panelTop,
                panelLeft + PANEL_WIDTH, panelTop + PANEL_HEIGHT,
                COLOR_PANEL
        );

        graphics.fill(panelLeft, panelTop, panelLeft + PANEL_WIDTH, panelTop + 1, COLOR_BORDER);
        graphics.fill(panelLeft, panelTop + PANEL_HEIGHT - 1, panelLeft + PANEL_WIDTH, panelTop + PANEL_HEIGHT, COLOR_BORDER);
        graphics.fill(panelLeft, panelTop, panelLeft + 1, panelTop + PANEL_HEIGHT, COLOR_BORDER);
        graphics.fill(panelLeft + PANEL_WIDTH - 1, panelTop, panelLeft + PANEL_WIDTH, panelTop + PANEL_HEIGHT, COLOR_BORDER);

        if (selectedTab == TAB_OBJECTIVES) {
            renderObjectives(graphics);
        } else {
            renderUpgrades(graphics);
        }

        drawVolumeBar(graphics);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    // ------------------------------------------------------------------
    // Music volume slider
    // ------------------------------------------------------------------

    private int volumeBarLeft() {
        return panelLeft - 26;
    }

    private void drawVolumeBar(GuiGraphics graphics) {
        int x = volumeBarLeft();
        int top = contentTop();
        int height = contentHeight();

        graphics.fill(x, top, x + 8, top + height, 0xFF1E1E1E);
        graphics.fill(x, top, x + 1, top + height, COLOR_BORDER);
        graphics.fill(x + 7, top, x + 8, top + height, COLOR_BORDER);

        int volume = ClientSettings.getMusicVolume();
        int filled = height * volume / 100;

        graphics.fill(x + 1, top + height - filled, x + 7, top + height, 0xFF63D63F);

        int knobY = top + height - filled - 2;
        graphics.fill(x - 2, knobY, x + 10, knobY + 4, 0xFFFFFFFF);

        String label = String.valueOf(volume);
        graphics.drawString(
                this.font,
                label,
                x + 4 - this.font.width(label) / 2,
                top - 12,
                0xFFE0E0E0,
                true
        );

        String title = "Vol";
        graphics.drawString(
                this.font,
                title,
                x + 4 - this.font.width(title) / 2,
                top - 22,
                0xFFBFBFBF,
                true
        );
    }

    private int volumeFromMouse(double mouseY) {
        int top = contentTop();
        int height = contentHeight();

        double ratio = 1.0D - (mouseY - top) / height;
        ratio = Math.max(0.0D, Math.min(1.0D, ratio));

        return (int) Math.round(ratio * 100.0D);
    }

    private boolean overVolumeBar(double mouseX, double mouseY) {
        int x = volumeBarLeft();

        return mouseX >= x - 4 && mouseX <= x + 12
                && mouseY >= contentTop() - 4 && mouseY <= contentBottom() + 4;
    }

    private void drawTabs(GuiGraphics graphics) {
        int tabTop = panelTop - TAB_HEIGHT;

        drawTab(graphics, panelLeft, tabTop, "Objetivos", selectedTab == TAB_OBJECTIVES);
        drawTab(graphics, panelLeft + PANEL_WIDTH - TAB_WIDTH, tabTop, "Mejoras", selectedTab == TAB_UPGRADES);
    }

    private void drawTab(GuiGraphics graphics, int x, int y, String label, boolean active) {
        graphics.fill(x, y, x + TAB_WIDTH, y + TAB_HEIGHT, active ? COLOR_TAB_ACTIVE : COLOR_TAB_INACTIVE);

        int border = active ? 0xFFFFFFFF : COLOR_BORDER;

        graphics.fill(x, y, x + TAB_WIDTH, y + 2, border);
        graphics.fill(x, y, x + 2, y + TAB_HEIGHT, border);
        graphics.fill(x + TAB_WIDTH - 2, y, x + TAB_WIDTH, y + TAB_HEIGHT, border);

        int textWidth = this.font.width(label);

        graphics.drawString(
                this.font,
                label,
                x + (TAB_WIDTH - textWidth) / 2,
                y + 8,
                active ? 0xFFFFFFFF : 0xFFBFBFBF,
                true
        );
    }

    private void renderObjectives(GuiGraphics graphics) {
        QuestManager manager = QuestBook.QUEST_MANAGER;
        List<Quest> quests = manager.getAllQuests();

        int total = quests.size() * QUEST_ROW;
        objectivesScroll = clampScroll(objectivesScroll, total);

        int top = contentTop();
        int bottom = contentBottom();
        int rowTop = top - objectivesScroll;

        for (Quest quest : quests) {
            if (rowTop + QUEST_ROW > top && rowTop < bottom) {
                QuestProgress progress = manager.getQuestProgress(quest.getId());

                int color = COLOR_ROW_LOCKED;

                if (progress != null) {
                    if (progress.isCompleted()) {
                        color = COLOR_ROW_COMPLETED;
                    } else if (progress.isActive()) {
                        color = COLOR_ROW_ACTIVE;
                    }
                }

                graphics.fill(
                        panelLeft + 8, rowTop,
                        panelLeft + PANEL_WIDTH - 8, rowTop + QUEST_ROW - 4,
                        color
                );

                graphics.drawString(
                        this.font,
                        quest.getTitle(),
                        panelLeft + 16,
                        rowTop + 8,
                        0xFFFFFFFF,
                        true
                );

                String progressText = quest.getProgressText();

                graphics.drawString(
                        this.font,
                        progressText,
                        panelLeft + PANEL_WIDTH - 16 - this.font.width(progressText),
                        rowTop + 8,
                        0xFFE0E0E0,
                        true
                );
            }

            rowTop += QUEST_ROW;
        }

        drawScrollbar(graphics, total, objectivesScroll);
    }

    private void renderUpgrades(GuiGraphics graphics) {
        QuestManager manager = QuestBook.QUEST_MANAGER;
        List<Upgrade> upgrades = manager.getUnlockedUpgrades();

        if (upgrades.isEmpty()) {
            String text = "Completa misiones para desbloquear mejoras";
            graphics.drawString(
                    this.font,
                    text,
                    panelLeft + (PANEL_WIDTH - this.font.width(text)) / 2,
                    panelTop + PANEL_HEIGHT / 2,
                    0xFFBFBFBF,
                    true
            );
            return;
        }

        int total = upgrades.size() * UPGRADE_ROW;
        upgradesScroll = clampScroll(upgradesScroll, total);

        int top = contentTop();
        int bottom = contentBottom();
        int rowTop = top - upgradesScroll;

        for (Upgrade upgrade : upgrades) {
            if (rowTop + UPGRADE_ROW > top && rowTop < bottom) {
                boolean active = manager.isUpgradeActive(upgrade.getId());

                graphics.fill(
                        panelLeft + 8, rowTop,
                        panelLeft + PANEL_WIDTH - 8, rowTop + UPGRADE_ROW - 4,
                        active ? COLOR_ROW_COMPLETED : COLOR_ROW_ACTIVE
                );

                graphics.drawString(
                        this.font,
                        upgrade.getTitle(),
                        panelLeft + 16,
                        rowTop + 7,
                        0xFFFFFFFF,
                        true
                );

                String subtitle = upgrade.getSubtitle();

                if (!subtitle.isEmpty()) {
                    graphics.pose().pushMatrix();
                    graphics.pose().translate(panelLeft + 16f, rowTop + 19f);
                    graphics.pose().scale(0.75f, 0.75f);
                    graphics.drawString(this.font, subtitle, 0, 0, 0xFFD9D9D9, false);
                    graphics.pose().popMatrix();
                }

                drawCheckbox(graphics, panelLeft + PANEL_WIDTH - 32, rowTop + 10, active);
            }

            rowTop += UPGRADE_ROW;
        }

        drawScrollbar(graphics, total, upgradesScroll);
    }

    private void drawCheckbox(GuiGraphics graphics, int x, int y, boolean checked) {
        graphics.fill(x, y, x + 14, y + 14, 0xFFE6E6E6);
        graphics.fill(x + 1, y + 1, x + 13, y + 13, 0xFF2B2B2B);

        if (checked) {
            // Green square inside the box.
            graphics.fill(x + 3, y + 3, x + 11, y + 11, 0xFF63D63F);
        }
    }

    private void drawScrollbar(GuiGraphics graphics, int totalHeight, int scroll) {
        int viewHeight = contentHeight();

        if (totalHeight <= viewHeight) {
            return;
        }

        int x = panelLeft + PANEL_WIDTH - 7;
        int top = contentTop();

        graphics.fill(x, top, x + 3, top + viewHeight, COLOR_SCROLL_TRACK);

        int thumbHeight = Math.max(18, viewHeight * viewHeight / totalHeight);
        int maxScroll = totalHeight - viewHeight;
        int thumbTop = top + (viewHeight - thumbHeight) * scroll / Math.max(1, maxScroll);

        graphics.fill(x, thumbTop, x + 3, thumbTop + thumbHeight, COLOR_SCROLL_THUMB);
    }

    // ------------------------------------------------------------------
    // Input
    // ------------------------------------------------------------------

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int delta = (int) Math.round(-scrollY * 18.0D);

        if (selectedTab == TAB_OBJECTIVES) {
            int total = QuestBook.QUEST_MANAGER.getAllQuests().size() * QUEST_ROW;
            objectivesScroll = clampScroll(objectivesScroll + delta, total);
        } else {
            int total = QuestBook.QUEST_MANAGER.getUnlockedUpgrades().size() * UPGRADE_ROW;
            upgradesScroll = clampScroll(upgradesScroll + delta, total);
        }

        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();

        if (event.button() == 0) {
            if (overVolumeBar(mouseX, mouseY)) {
                draggingVolume = true;
                ClientSettings.setMusicVolume(volumeFromMouse(mouseY));
                return true;
            }

            int tabTop = panelTop - TAB_HEIGHT;

            if (inside(mouseX, mouseY, panelLeft, tabTop, TAB_WIDTH, TAB_HEIGHT)) {
                selectedTab = TAB_OBJECTIVES;
                return true;
            }

            if (inside(mouseX, mouseY, panelLeft + PANEL_WIDTH - TAB_WIDTH, tabTop, TAB_WIDTH, TAB_HEIGHT)) {
                selectedTab = TAB_UPGRADES;
                return true;
            }

            if (selectedTab == TAB_UPGRADES && toggleUpgradeAt(mouseX, mouseY)) {
                return true;
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (draggingVolume) {
            ClientSettings.setMusicVolume(volumeFromMouse(event.y()));
            return true;
        }

        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (draggingVolume) {
            draggingVolume = false;
            ClientSettings.save();
            return true;
        }

        return super.mouseReleased(event);
    }

    private boolean toggleUpgradeAt(double mouseX, double mouseY) {
        List<Upgrade> upgrades = QuestBook.QUEST_MANAGER.getUnlockedUpgrades();

        int top = contentTop();
        int rowTop = top - upgradesScroll;

        for (Upgrade upgrade : upgrades) {
            if (mouseY >= top && mouseY < contentBottom()
                    && inside(mouseX, mouseY, panelLeft + 8, rowTop, PANEL_WIDTH - 16, UPGRADE_ROW - 4)) {
                toggleUpgrade(upgrade.getId());
                return true;
            }

            rowTop += UPGRADE_ROW;
        }

        return false;
    }

    private void toggleUpgrade(String upgradeId) {
        Minecraft client = Minecraft.getInstance();
        var server = client.getSingleplayerServer();

        if (server == null) {
            QuestBook.QUEST_MANAGER.toggleUpgrade(upgradeId);
            return;
        }

        server.execute(() -> {
            QuestBook.QUEST_MANAGER.toggleUpgrade(upgradeId);

            var player = client.player == null ? null
                    : server.getPlayerList().getPlayer(client.player.getUUID());

            if (player != null) {
                UpgradeApplier.applyAll(player, QuestBook.QUEST_MANAGER);
            }
        });
    }

    private int clampScroll(int scroll, int totalHeight) {
        int max = Math.max(0, totalHeight - contentHeight());
        return Math.max(0, Math.min(scroll, max));
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
