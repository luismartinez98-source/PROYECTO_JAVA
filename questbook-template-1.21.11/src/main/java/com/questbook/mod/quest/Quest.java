package com.questbook.mod.quest;

import java.util.ArrayList;
import java.util.List;

public class Quest {

    private final String id;
    private final String title;
    private final String description;

    private final List<QuestObjective> objectives;

    private Upgrade upgrade;

    public Quest(String id, String title, String description) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Quest ID cannot be empty.");
        }

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Quest title cannot be empty.");
        }

        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Quest description cannot be empty.");
        }

        this.id = id;
        this.title = title;
        this.description = description;
        this.objectives = new ArrayList<>();
    }

    public void addObjective(QuestObjective objective) {
        if (objective == null) {
            throw new IllegalArgumentException("Objective cannot be null.");
        }

        objectives.add(objective);
    }

    public void setUpgrade(Upgrade upgrade) {
        this.upgrade = upgrade;
    }

    public Upgrade getUpgrade() {
        return upgrade;
    }

    public boolean isCompleted() {
        return !objectives.isEmpty()
                && objectives.stream().allMatch(QuestObjective::isCompleted);
    }

    public int getCompletedObjectives() {
        int done = 0;
        for (QuestObjective objective : objectives) {
            if (objective.isCompleted()) {
                done++;
            }
        }
        return done;
    }

    /**
     * Short progress text such as "2/5", using the first objective.
     */
    public String getProgressText() {
        if (objectives.isEmpty()) {
            return "0/0";
        }

        QuestObjective first = objectives.get(0);
        return first.getCurrentAmount() + "/" + first.getRequiredAmount();
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public List<QuestObjective> getObjectives() {
        return List.copyOf(objectives);
    }
}
