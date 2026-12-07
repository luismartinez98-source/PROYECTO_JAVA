
package com.questbook.mod.quest;

public class QuestObjective {

    private final String description;
    private final int requiredAmount;
    private int currentAmount;

    public QuestObjective(String description, int requiredAmount) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Objective description cannot be empty.");
        }

        if (requiredAmount <= 0) {
            throw new IllegalArgumentException("Required amount must be greater than zero.");
        }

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

    public boolean isCompleted() {
        return currentAmount >= requiredAmount;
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
