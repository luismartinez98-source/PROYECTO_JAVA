
package com.questbook.mod.quest;

public class QuestProgress {

    private final String questId;
    private boolean active;
    private boolean completed;

    public QuestProgress(String questId) {
        if (questId == null || questId.isBlank()) {
            throw new IllegalArgumentException("Quest ID cannot be empty.");
        }

        this.questId = questId;
        this.active = false;
        this.completed = false;
    }

    public void activate() {
        if (!completed) {
            active = true;
        }
    }

    public void complete() {
        active = false;
        completed = true;
    }

    public void restoreState(boolean active, boolean completed) {
        this.completed = completed;
        this.active = active && !completed;
    }
    public String getQuestId() {
        return questId;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isCompleted() {
        return completed;
    }
}
