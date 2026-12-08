
package com.questbook.mod.quest;

public class QuestObjective {

    private final ObjectiveType type;
    private final String targetId;
    private final String description;
    private final int requiredAmount;

    private int currentAmount;

    public QuestObjective(
            ObjectiveType type,
            String targetId,
            String description,
            int requiredAmount
    ) {
        if (type == null) {
            throw new IllegalArgumentException("Objective type cannot be null.");
        }

        if (targetId == null || targetId.isBlank()) {
            throw new IllegalArgumentException("Target ID cannot be empty.");
        }

        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Objective description cannot be empty.");
        }

        if (requiredAmount <= 0) {
            throw new IllegalArgumentException("Required amount must be greater than zero.");
        }

        this.type = type;
        this.targetId = targetId;
        this.description = description;
        this.requiredAmount = requiredAmount;
        this.currentAmount = 0;
    }

    public void addProgress(int amount) {
        if (amount <= 0) {
            return;
        }

        currentAmount = Math.min(currentAmount + amount, requiredAmount);
    }
    public void setCurrentAmount(int amount) {
        currentAmount = Math.max(0, Math.min(amount, requiredAmount));
    }

    public boolean isCompleted() {
        return currentAmount >= requiredAmount;
    }

    public ObjectiveType getType() {
        return type;
    }

    public String getTargetId() {
        return targetId;
    }

    public String getDescription() {
        return description;
    }

    public int getRequiredAmount() {
        return requiredAmount;
    }

    public int getCurrentAmount() {
        return currentAmount;
    }
}
