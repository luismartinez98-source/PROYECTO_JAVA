package com.questbook.mod.quest;

/**
 * A quest completion event that the client shows at the top of the screen.
 */
public record QuestNotification(String questTitle, String upgradeTitle) {

    public boolean hasUpgrade() {
        return upgradeTitle != null && !upgradeTitle.isBlank();
    }
}
