
package com.questbook.mod.quest;

import java.util.ArrayList;
import java.util.List;

public class Quest {

    private final String id;
    private final String title;
    private final String description;

    private final List<QuestObjective> objectives;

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

    public boolean isCompleted() {
        return !objectives.isEmpty()
                && objectives.stream().allMatch(QuestObjective::isCompleted);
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
